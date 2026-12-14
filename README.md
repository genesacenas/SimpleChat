# SimpleChat: chat through a relay, encrypted in v2

Blocks: 1 Message model, 2 Relay server, 3 Network client, 4 Chat UI, 5 Encryption.
No Gradle.

## v2 encryption (1.1.0)
Set the same Passphrase on both phones: messages travel as AES-256-GCM
ciphertext (PBKDF2, 120k rounds), the relay sees only ENC1: gibberish.
Empty passphrase = plain v1 mode, incoming plain text marked [plain].
Wrong passphrase fails loudly: "! cannot decrypt".

## Run the relay (PC, Termux or VPS)
    javac relay/RelayServer.java
    java -cp relay RelayServer 5000

## Build the APK
Push to GitHub (Actions builds it), or run `sh build.sh` with the Android SDK installed.
The debug key is new on each CI build, so uninstall the old app before installing a new one.

## Use it
Phone A: relay 192.168.x.x:5000, My ID `alice`, Contact ID `bob`
Phone B: same relay, My ID `bob`, Contact ID `alice`
(Phones must reach the relay: same Wi-Fi, or a public server.)

## v1.2.0
Own launcher icon (chat bubble + lock). Relay, IDs and passphrase
are remembered between opens. "Generate my ID" makes an
unguessable 16-hex ID for distance use — share it with your
contact, they put it in Contact ID.

## Classroom exercises
- Read relay/RelayServer.java first: it is the whole "outside server" idea.
- What happens if you fetch twice? (poll deletes.)
- Add a timestamp to each line in the UI.
