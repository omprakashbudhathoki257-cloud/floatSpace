# FloatSpace compatibility report

## Public API path implemented

FloatSpace obtains the selected package's public launcher intent with `PackageManager.getLaunchIntentForPackage()`. It creates `ActivityOptions.makeBasic()`, sets a display-aware `Rect` with `setLaunchBounds()`, and starts the real installed application. Exceptions and security rejections are surfaced in the UI.

## What can and cannot be verified by the app

The start call only proves that Android accepted a launch request. It does not prove that ColorOS rendered a freeform window. Android does not expose a general public API that lets a third-party app inspect or control another application's final window mode. Therefore the app deliberately reports a request as sent, not as “floating confirmed.”

## OPPO / ColorOS 14 test matrix

| Test | Expected observation | Interpretation |
|---|---|---|
| Launch Instagram from Apps | Floating, split-screen, or fullscreen | ColorOS and Instagram decide the mode |
| Launch YouTube from Apps | Floating, split-screen, or fullscreen | ColorOS and YouTube decide the mode |
| Drag the FloatSpace bubble | Bubble moves and position persists | Overlay service is working |
| Disable bubble | Bubble is removed | Foreground service is stopped |

The first two rows must be tested on the physical OPPO device. A result cannot be truthfully predicted from a generic Android emulator build.

## Explicit non-goals

FloatSpace does not use root access, hidden APIs, private OPPO APIs, accessibility abuse, screen mirroring, or recreated app interfaces. It does not claim ownership of external windows and cannot add resize/minimize/close controls where the system does not provide them.
