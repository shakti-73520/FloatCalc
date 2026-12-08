# FloatCalc Direct Toggle — Prompt for the Other App's Agent

Copy and paste the prompt below to the coding agent working on your other Android app:

---

```text
Wire the calculator icon button inside the "More Tools" dialog so that tapping it directly opens or hides the external FloatCalc overlay calculator app (`com.floatcalc.app`) without launching any orb or switching screens.

Requirements:
1. AndroidManifest.xml (Android 11+ package visibility):
   Add a `<queries>` block inside `<manifest>` so this app can resolve and launch FloatCalc on Android 11+:
   <queries>
       <package android:name="com.floatcalc.app" />
       <intent>
           <action android:name="com.floatcalc.app.action.TOGGLE_DIRECT_CALCULATOR" />
       </intent>
   </queries>

2. Calculator button click handler inside the "More Tools" dialog:
   - Keep the existing calculator button UI and placement inside the "More Tools" dialog unchanged.
   - On tap, dismiss the "More Tools" dialog (so it does not block the floating calculator) and fire an explicit toggle Intent to FloatCalc:
     val intent = Intent("com.floatcalc.app.action.TOGGLE_DIRECT_CALCULATOR").apply {
         setPackage("com.floatcalc.app")
     }
     try {
         context.startActivity(intent)
     } catch (_: ActivityNotFoundException) {
         Toast.makeText(context, "FloatCalc is not installed", Toast.LENGTH_SHORT).show()
     }
   - If launching from a non-Activity Context, also add `addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)`.

3. Toggle behavior (do NOT track open/closed state in this app):
   - Do not add any local boolean state, service binding, or broadcast receiver to track whether FloatCalc is open or closed.
   - FloatCalc owns the toggle state internally:
     * First tap opens the floating calculator window directly on top of this app (no floating orb).
     * Next tap hides/closes the floating calculator window cleanly.
     * If FloatCalc does not yet have "Display over other apps" permission, FloatCalc automatically opens Android's overlay permission settings for the user.
   - Do not modify any other buttons or tools in the "More Tools" dialog.
```
