#!/usr/bin/env bash
# Makes the certificates for tests/java/Tls.java in the directory $1: an
# authority (ca.pem) and servers whose certificate is good, for another host
# (wrong), too old (expired) or from an authority nobody knows (stranger).
set -euo pipefail
cd "$1"
new() { openssl req -newkey ec -pkeyopt ec_paramgen_curve:prime256v1 -nodes -keyout "$1.key" -subj "/CN=$1" "${@:2}" 2>/dev/null; }
for a in ca other; do
  new $a -x509 -days 30 -out $a.crt -addext basicConstraints=critical,CA:TRUE -addext keyUsage=critical,keyCertSign
done
server() { # name authority host dates...
  new "$1" -out "$1.csr"
  printf 'subjectAltName=%s\nbasicConstraints=CA:FALSE\n' "$3" > "$1.ext"
  openssl x509 -req -in "$1.csr" -CA "$2.crt" -CAkey "$2.key" -CAcreateserial -extfile "$1.ext" -out "$1.crt" "${@:4}" 2>/dev/null
  cat "$1.key" "$1.crt" > "$1.pem"
}
server good ca DNS:localhost,IP:127.0.0.1 -days 30
server wrong ca DNS:elsewhere.example -days 30
server stranger other DNS:localhost -days 30
# For tests/weather.py.
server weather ca DNS:api.open-meteo.com,DNS:geocoding-api.open-meteo.com -days 30
# x509 -not_before is new in OpenSSL 3.4, so this one goes through "ca".
new expired -out expired.csr
printf 'subjectAltName=DNS:localhost\nbasicConstraints=CA:FALSE\n' > expired.ext
: > index.txt
printf '[ca]\ndefault_ca=c\n[c]\ndatabase=index.txt\nnew_certs_dir=.\nserial=ca.srl\ndefault_md=sha256\npolicy=p\n[p]\ncommonName=supplied\n' > ca.cnf
openssl ca -config ca.cnf -batch -notext -in expired.csr -cert ca.crt -keyfile ca.key -extfile expired.ext \
  -startdate 20200101000000Z -enddate 20200201000000Z -out expired.crt 2>/dev/null
cat expired.key expired.crt > expired.pem
mkdir trusted
cp ca.crt trusted/ca.pem
