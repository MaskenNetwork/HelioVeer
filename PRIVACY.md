# Privacy

HelioVeer does not require an account and has no application backend, advertising SDK or analytics SDK. The source code and downloadable APK contain no maintainer device backups, saved coordinates or signing keys.

## Data kept on your phone

The app stores your settings, chosen city or phone coordinates, time zone, last location timestamp, automation state and a bounded local operation log in Android's app-private storage. The operation log records state transitions, timing and UI event metadata such as package/class names and window identifiers; it does not record screen images, message text or the contents of form fields. These files are not uploaded by HelioVeer. Android app backup is disabled in the manifest. Uninstalling the app removes its local data.

The optional city catalog is stored in the same private directory and can be removed from the app without removing the selected city or settings.

## Network requests

| Action | Service | Information involved |
| --- | --- | --- |
| Search for a city online | `geocoding-api.open-meteo.com` | The text you enter, chosen language and any country filter. GPS coordinates are not included in these search requests. |
| Download or update the optional offline catalog | `download.geonames.org` | Requests for `cities500.zip` and administrative-region data. No GPS coordinates or search text. |
| Resolve the name of the phone's location | Android Geocoder | Coordinates are passed to Android's geocoding provider, which may use the network under its own terms. This step is not required for local solar calculations to work. |

As with other network requests, external services can receive connection metadata such as your IP address. Their own privacy policies and service terms apply. Opening attribution or support links uses your selected browser or external app.

## Permissions

* **Location** is optional: you can choose a city instead. If granted, the phone's position is used to calculate solar times. Background location is separately requested for updates during trips.
* **Accessibility** is enabled explicitly in Android settings. During a theme-change attempt, HelioVeer examines Android Auto's settings controls on the phone and operates the day/night preference. It does not unlock the phone. You can revoke the service in Android settings at any time.
* **Exact alarms** help schedule changes at the configured time. Without authorization, Android may delay them.
* **Internet** is used for city search, optional catalog downloads and the device's geocoding provider, as described above.
* **Receive boot completed** restores scheduling after a reboot.

The public release disables debugging and contains no laboratory receiver or instrumentation component. Please avoid publishing private coordinates, device identifiers or unrelated notifications when reporting an issue.
