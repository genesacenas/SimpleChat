# SimpleChat: chat through a relay, encrypted in v2

Blocks: 1 Message model, 2 Relay server, 3 Network client, 4 Chat UI, 5 Encryption.
No Gradle.

![SimpleChat encrypted on the phone: correct passphrase reads, wrong passphrase refused](docs/simplechat-encrypted.jpg)

## v2 encryption (1.1.0)
Set the same Passphrase on both phones: messages travel as AES-256-GCM
ciphertext (PBKDF2, 120k rounds), the relay sees only ENC1: gibberish.
Empty passphrase = plain v1 mode, incoming plain text marked [plain].
Wrong passphrase fails loudly: "! cannot decrypt".

Device-proven Dec 14, 2026 on a Galaxy A16: encrypted send, correct
passphrase readable, wrong passphrase refused — all in the screenshot above.

## Run the relay (PC, Termux or VPS)
    javac relay/RelayServer.java
    java -cp relay RelayServer 5000

## Build the APK
Push to GitHub (Actions builds it), or run `sh build.sh` with the Android SDK installed.
Releases are signed with the permanent SimpleChat key, so a newer APK
installs over the old one — no uninstall needed.

## Download
Latest APK: GitHub Releases, `SimpleChat-v<tag>.apk`.
Package `com.bainamigo.simplechat`, INTERNET permission only.

## Use it
Phone A: relay 192.168.x.x:5000, My ID `alice`, Contact ID `bob`
Phone B: same relay, My ID `bob`, Contact ID `alice`
(Phones must reach the relay: same Wi-Fi, or a public server.)

## Classroom exercises
- Read relay/RelayServer.java first: it is the whole "outside server" idea.
- What happens if you fetch twice? (poll deletes.)
- Add a timestamp to each line in the UI.
- Send with a passphrase, then read the relay queue: what does the relay see?
