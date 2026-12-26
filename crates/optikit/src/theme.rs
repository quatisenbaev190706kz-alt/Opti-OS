//! System palette. Petrol and amber: petrol carries actions, amber marks the
//! one thing on screen that is live (a running timer, the current value).

#[derive(Clone, Copy, PartialEq, Debug)]
pub struct Theme {
    pub dark: bool,
    pub bg: u32,
    pub surface: u32,
    pub raised: u32,
    pub ink: u32,
    pub dim: u32,
    pub accent: u32,
    pub on_accent: u32,
    pub mark: u32,
    pub danger: u32,
}

pub const LIGHT: Theme = Theme {
    dark: false,
    bg: 0xffe9eeee,
    surface: 0xfffbfcfc,
    raised: 0xffd8e1e1,
    ink: 0xff0f262b,
    dim: 0xff566b70,
    accent: 0xff0e5a66,
    on_accent: 0xffffffff,
    mark: 0xffb87900,
    danger: 0xffa8322a,
};

pub const DARK: Theme = Theme {
    dark: true,
    bg: 0xff0b1619,
    surface: 0xff14252a,
    raised: 0xff21363c,
    ink: 0xffe6efef,
    dim: 0xff8fa5a9,
    accent: 0xff7cc7cc,
    on_accent: 0xff06282d,
    mark: 0xfff2b632,
    danger: 0xfff08a7e,
};

pub fn get(dark: bool) -> Theme {
    if dark {
        DARK
    } else {
        LIGHT
    }
}
