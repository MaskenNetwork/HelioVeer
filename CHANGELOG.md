# Changelog

## 0.4.4

* HelioVeer listens for the documented Android Auto connection broadcast and checks the Maps theme when the phone connects, even when the HelioVeer screen is closed.
* HelioVeer ascolta il segnale di connessione di Android Auto e verifica il tema delle mappe al collegamento, anche quando la schermata di HelioVeer è chiusa.

## 0.4.3

Home redesign and navigation fixes. Updates from 0.4.2 preserve settings and permissions; the package and release signing identity are unchanged.

* Fixed home layout observers accumulating across menu navigation and recalculating sizes from pending layout requests. Returning from another section keeps one stable home layout.
* City name and Change city action now share one row; the Automation title and explanation stay left aligned and vertically centred beside the switch.
* About places the logo beside the title and tagline, includes the GitHub repository and adds a Donation section linking to the same PayPal page as the README.
* About reads the installed package version instead of a hardcoded version string.
* Home previews now show a curved sun/moon path, a changing sky and two horizon slivers at zero. The logo-inspired sun and crescent share the same body diameter; the moon's three stars fade as whole shapes near the horizon.
* Natural sunrise/sunset times appear beside the selected Maps change times. Sliders update the scene immediately and retain the −120/+120 minute scale. Tapping a natural time resets its slider.
* More compact city, automation and save controls; scene heights adapt to the measured viewport, with scrolling retained for small screens and enlarged text. Clock columns stack when enlarged numbers cannot fit side by side.
* Daily solar times are cached by date, location and time zone instead of recalculating the whole schedule while dragging.
* 918 additional JVM checks for scene geometry, whole stars and adaptive sizing; 203 matching English/Italian resources.

## 0.4.2

The application package is `it.helioveer.app`, with the visible name **HelioVeer**. Official updates use the same production signing identity.

* Consistent navigation with the menu in the upper-right corner, clearer action buttons and improved setup, permission and city-search screens.
* Italian/English flag selector adapted from Travel_Route_Animation, replacing automatic language selection while preserving the current language on upgrade.
* Offline city search indexes the name variants already supplied by GeoNames. Existing catalogs keep working and can be updated to add these names.
* Simplified offline catalog screen and a monochrome appearance icon traced from the original HelioVeer logo.
* 139 JVM checks, 14 SQLite search checks and validation of 193 English/Italian string resources.
