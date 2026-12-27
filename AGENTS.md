# Rilasci HelioVeer

Quando il proprietario approva le modifiche all'app, prepara la release firmata su GitHub.

1. Identifica l'ultima release pubblicata. Aggiorna la versione visibile e assegna un `versionCode` maggiore in `app/AndroidManifest.xml`. Riporta le modifiche approvate nella nuova sezione di `CHANGELOG.md`.
2. Esegui `python3 scripts/check.py` e porta le modifiche approvate su `main`.
3. Avvia **Prepare Android release** su `main`, senza selezionare **Verify only**. Il workflow firma l'APK nell'ambiente `android-release`, usa come riferimento la release pubblica più recente e crea una bozza su GitHub.
4. Verifica gli allegati, condividi il link alla bozza e attendi l'approvazione per pubblicarla. Per i dettagli consulta il [README italiano](docs/README.it.md#preparare-un-aggiornamento).
