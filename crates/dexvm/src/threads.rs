//! Java threads. The interpreter switches between them itself: a thread is a
//! stack and a list of frames, and it gives way when it has to wait or when
//! its time is up. So one thread of the operating system runs everything, the
//! heap needs no locks, and a waiting thread costs only its memory.
//!
//! A native method that cannot finish yet notes what it waits for and returns
//! `PAUSED`. The call instruction runs again when that has happened, so such
//! methods look at the state first and never do a thing twice.
//!
//! The main thread is special: it runs inside calls from the window's event
//! loop. The others run between frames, or while the main thread waits.
//!
//! One limit: a thread that waits inside Java code called by a native method
//! (a static initialiser, a toString) sits on the stack of the operating
//! system, and whoever is below it there cannot go on before it does.

use crate::vm::{Frame, MethodId, Ref, Vm, R};
use optikit::app::Waits;
use optikit::sys::{self, now_ms};
use std::os::fd::RawFd;

/// In place of an exception: the thread has to wait, or its time is up.
pub const PAUSED: Ref = u32::MAX;
pub const MAIN: usize = 0;

/// Registers; the main thread has more, see vm.rs.
const STACK: usize = 1 << 16;
const MAX_THREADS: usize = 256;
/// Loop iterations and calls between looks at the clock.
pub const FUEL: i32 = 5000;
/// How long one thread runs before the next one, ms.
const SLICE: u64 = 4;
/// How long the main thread may be busy before the others get a share, ms.
const MAIN_SLICE: u64 = 60;

const ILLEGAL_MONITOR: &str = "Ljava/lang/IllegalMonitorStateException;";
const INTERRUPTED: &str = "Ljava/lang/InterruptedException;";

#[derive(Clone, Copy, PartialEq, Debug)]
pub enum Wait {
    /// Can go on.
    Nothing,
    /// ms since boot
    Until(u64),
    /// Descriptor, poll(2) events, deadline (0 = none).
    Fd(RawFd, i16, u64),
    /// Somebody else is inside `synchronized`.
    Monitor(Ref),
    /// Object.wait; deadline, 0 = none.
    Notify(u64),
    /// Somebody else is initialising the class.
    Class(u32),
}

struct Waiting {
    obj: Ref,
    /// how many times the monitor was held
    count: u32,
    notified: bool,
    since: u64,
}

pub struct Thread {
    /// the java.lang.Thread; 0 for the main one
    pub object: Ref,
    // The thread that runs has these in the Vm itself.
    pub stack: Vec<u32>,
    pub top: usize,
    pub frames: Vec<Frame>,
    wait: Wait,
    waiting: Option<Waiting>,
    pub interrupted: bool,
    yielded: bool,
    /// It has calls on the stack of the operating system and can only go on
    /// from there.
    active: bool,
    dead: bool,
}

impl Thread {
    pub fn new(object: Ref, stack: usize) -> Thread {
        Thread {
            object,
            stack: vec![0; stack],
            top: 0,
            frames: vec![],
            wait: Wait::Nothing,
            waiting: None,
            interrupted: false,
            yielded: false,
            active: false,
            dead: false,
        }
    }
}

pub struct Monitor {
    pub obj: Ref,
    owner: usize,
    count: u32,
}

impl Vm {
    fn switch(&mut self, to: usize) -> usize {
        let from = std::mem::replace(&mut self.cur, to);
        for i in [from, to] {
            let t = &mut self.threads[i];
            std::mem::swap(&mut t.stack, &mut self.stack);
            std::mem::swap(&mut t.top, &mut self.top);
            std::mem::swap(&mut t.frames, &mut self.frames);
        }
        from
    }

    /// References only the threads know of, for the garbage collector.
    pub fn thread_roots(&self, todo: &mut Vec<Ref>) {
        for t in &self.threads {
            todo.extend(&t.stack[..t.top.min(t.stack.len())]);
            todo.push(t.object);
            todo.extend(t.waiting.iter().map(|w| w.obj));
        }
        todo.extend(self.monitors.iter().map(|m| m.obj));
    }

    /// Starts `method` of `object` on a new thread.
    pub fn spawn(&mut self, object: Ref, method: MethodId) -> R<()> {
        let free = self.threads.iter().skip(1).position(|t| t.dead).map(|i| i + 1);
        if free.is_none() && self.threads.len() >= MAX_THREADS {
            return Err(self.throw("Ljava/lang/OutOfMemoryError;", "too many threads"));
        }
        let t = Thread::new(object, STACK);
        let i = free.unwrap_or(self.threads.len());
        if i < self.threads.len() {
            self.threads[i] = t;
        } else {
            self.threads.push(t);
        }
        let from = self.switch(i);
        self.stack[0] = object;
        let r = self.enter(method);
        self.switch(from);
        r.map(|_| ())
    }

    /// Stops the current thread until `w` has happened.
    pub fn wait_for<T>(&mut self, w: Wait) -> R<T> {
        self.threads[self.cur].wait = w;
        Err(PAUSED)
    }

    /// Whether the current thread must stop waiting; resets the mark.
    pub fn was_interrupted(&mut self) -> bool {
        std::mem::take(&mut self.threads[self.cur].interrupted)
    }

    /// Called now and then by the running code. Lets others run if the time
    /// of this thread is up.
    #[cold]
    pub fn tick(&mut self) -> R<()> {
        self.fuel = FUEL;
        if self.wants_gc() {
            self.collect();
        }
        if self.threads.len() == 1 || self.hold > 0 || now_ms() < self.slice_end {
            return Ok(());
        }
        self.wait_for(Wait::Nothing)
    }

    fn ready(&self, i: usize, now: u64) -> bool {
        let t = &self.threads[i];
        let due = |d: u64| d != 0 && now >= d;
        match t.wait {
            Wait::Nothing => true,
            Wait::Until(d) => t.interrupted || now >= d,
            Wait::Fd(fd, ev, d) => due(d) || sys::poll_for(&[(fd, ev)], Some(0))[0],
            Wait::Monitor(o) => self.monitors.iter().all(|m| m.obj != o || m.owner == i),
            Wait::Notify(d) => t.interrupted || due(d) || t.waiting.as_ref().is_some_and(|w| w.notified),
            Wait::Class(c) => !self.initialising(c),
        }
    }

    /// Runs the threads that can go on until `end`, each for its share.
    /// Returns whether any did.
    pub fn run_others(&mut self, end: u64) -> bool {
        let mut any = false;
        loop {
            let mut ran = false;
            for i in 1..self.threads.len() {
                let now = now_ms();
                if any && now >= end {
                    return true;
                }
                let t = &self.threads[i];
                if t.dead || t.active || !self.ready(i, now) {
                    continue;
                }
                let me = self.switch(i);
                self.threads[i].wait = Wait::Nothing;
                self.threads[i].active = true;
                let slice = std::mem::replace(&mut self.slice_end, now + SLICE);
                self.fuel = FUEL;
                let r = self.run(0);
                self.slice_end = slice;
                self.threads[i].active = false;
                if r != Err(PAUSED) {
                    if let Err(e) = r {
                        // Thread.run0 catches everything, so it failed itself.
                        self.describe(e).lines().for_each(|l| optikit::log!("opti-dex: {l}"));
                    }
                    self.monitors.retain(|m| m.owner != i);
                    let t = &mut self.threads[i];
                    (t.dead, t.object, t.waiting) = (true, 0, None);
                    self.stack = vec![];
                    self.top = 0;
                }
                self.switch(me);
                (any, ran) = (true, true);
            }
            if !ran {
                return any;
            }
        }
    }

    /// A call from the window's event loop starts.
    pub fn begin(&mut self) {
        self.slice_end = now_ms() + MAIN_SLICE;
        self.fuel = FUEL;
    }

    /// The current thread waits right here, on the stack of the operating
    /// system, while others run.
    pub fn pause(&mut self) {
        let me = self.cur;
        let was = std::mem::replace(&mut self.threads[me].active, true);
        if self.threads[me].wait == Wait::Nothing {
            self.run_others(now_ms() + SLICE);
        }
        while !self.ready(me, now_ms()) {
            if !self.run_others(now_ms() + SLICE) {
                let mut w = self.waits();
                self.add_wait(me, &mut w);
                // Without anything to wait for this is a deadlock; stay calm.
                let ms = w.at.map_or(1000, |t| t.saturating_sub(now_ms()));
                sys::poll_for(&w.fds, Some(ms));
            }
        }
        self.threads[me].wait = Wait::Nothing;
        self.threads[me].active = was;
        self.slice_end = now_ms() + if me == MAIN { MAIN_SLICE } else { SLICE };
    }

    fn add_wait(&self, i: usize, w: &mut Waits) {
        let mut at = |d: u64| w.at = Some(w.at.map_or(d, |a| a.min(d)));
        match self.threads[i].wait {
            Wait::Until(d) => at(d),
            Wait::Fd(fd, ev, d) => {
                if d != 0 {
                    at(d);
                }
                w.fds.push((fd, ev));
            }
            Wait::Notify(d) if d != 0 => at(d),
            _ => {}
        }
        if self.ready(i, now_ms()) {
            w.at = Some(0);
        }
    }

    /// When a background thread can go on.
    pub fn waits(&self) -> Waits {
        let mut w = Waits::default();
        for (i, t) in self.threads.iter().enumerate().skip(1) {
            if !t.dead && !t.active {
                self.add_wait(i, &mut w);
            }
        }
        w
    }

    // --- monitors ---

    /// synchronized (o) {
    pub fn lock(&mut self, o: Ref) -> R<()> {
        match self.monitors.iter_mut().rev().find(|m| m.obj == o) {
            None => self.monitors.push(Monitor { obj: o, owner: self.cur, count: 1 }),
            Some(m) if m.owner == self.cur => m.count += 1,
            Some(_) => return self.wait_for(Wait::Monitor(o)),
        }
        Ok(())
    }

    /// }
    pub fn unlock(&mut self, o: Ref) -> R<()> {
        let i = self.held(o)?;
        self.monitors[i].count -= 1;
        if self.monitors[i].count == 0 {
            self.monitors.swap_remove(i);
        }
        Ok(())
    }

    pub fn holds(&self, o: Ref) -> bool {
        self.monitors.iter().any(|m| m.obj == o && m.owner == self.cur)
    }

    fn held(&mut self, o: Ref) -> R<usize> {
        let me = self.cur;
        match self.monitors.iter().rposition(|m| m.obj == o && m.owner == me) {
            Some(i) => Ok(i),
            None => Err(self.throw(ILLEGAL_MONITOR, "the object is not locked by this thread")),
        }
    }

    /// Object.wait until `deadline` (0 = for ever).
    pub fn object_wait(&mut self, o: Ref, deadline: u64) -> R<u64> {
        let me = self.cur;
        let Some(w) = &self.threads[me].waiting else {
            let i = self.held(o)?;
            if self.was_interrupted() {
                return Err(self.throw(INTERRUPTED, ""));
            }
            let count = self.monitors.swap_remove(i).count;
            self.waits_begun += 1;
            self.threads[me].waiting = Some(Waiting { obj: o, count, notified: false, since: self.waits_begun });
            return self.wait_for(Wait::Notify(deadline));
        };
        let (count, notified) = (w.count, w.notified);
        if !self.ready_after_wait(me, deadline) {
            return self.wait_for(Wait::Notify(deadline));
        }
        if self.monitors.iter().any(|m| m.obj == o) {
            return self.wait_for(Wait::Monitor(o));
        }
        self.monitors.push(Monitor { obj: o, owner: me, count });
        self.threads[me].waiting = None;
        if !notified && self.was_interrupted() {
            return Err(self.throw(INTERRUPTED, ""));
        }
        Ok(0)
    }

    fn ready_after_wait(&self, i: usize, deadline: u64) -> bool {
        let t = &self.threads[i];
        t.interrupted || t.waiting.as_ref().is_some_and(|w| w.notified) || deadline != 0 && now_ms() >= deadline
    }

    pub fn notify(&mut self, o: Ref, all: bool) -> R<()> {
        self.held(o)?;
        let mut v: Vec<&mut Waiting> = self.threads.iter_mut().filter_map(|t| t.waiting.as_mut()).filter(|w| w.obj == o && !w.notified).collect();
        v.sort_by_key(|w| w.since);
        v.into_iter().take(if all { usize::MAX } else { 1 }).for_each(|w| w.notified = true);
        Ok(())
    }

    // --- for java.lang.Thread ---

    /// Waits until `t`, ms since boot.
    pub fn sleep_until(&mut self, t: u64) -> R<u64> {
        if self.was_interrupted() {
            return Err(self.throw(INTERRUPTED, "sleep interrupted"));
        }
        if now_ms() >= t {
            return Ok(0);
        }
        self.wait_for(Wait::Until(t))
    }

    pub fn yield_now(&mut self) -> R<u64> {
        let t = &mut self.threads[self.cur];
        t.yielded = !t.yielded;
        if t.yielded {
            return self.wait_for(Wait::Nothing);
        }
        Ok(0)
    }

    pub fn interrupt(&mut self, object: Ref) {
        // The main thread's object is not known here; it asks with 0.
        if let Some(t) = self.threads.iter_mut().find(|t| t.object == object && !t.dead) {
            t.interrupted = true;
        }
    }

    pub fn interrupted(&self, object: Ref) -> bool {
        self.threads.iter().any(|t| t.object == object && !t.dead && t.interrupted)
    }

    /// Whoever waits for the descriptor has to look again: it is gone.
    pub fn wake_fd(&mut self, fd: RawFd) {
        for t in &mut self.threads {
            if matches!(t.wait, Wait::Fd(f, ..) if f == fd) {
                t.wait = Wait::Nothing;
            }
        }
    }
}
