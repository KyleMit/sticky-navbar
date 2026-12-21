# Update and store page handoff

For the agent working in Google Play Console. Navbar 0.1.0 is already live on **Internal testing**. This uploads 0.1.2, with the new icon and a privacy policy link, and fills in the store page.

The [rules in the first handoff](play-console-handoff.md#rules) still apply: internal testing only, ask the owner before any legal declaration or rollout, and never open Splotch's `keystore.properties`.

## Shared answers

| | |
| --- | --- |
| Public contact email | `kylemit.dev@gmail.com` |
| Privacy policy | `https://github.com/KyleMit/sticky-navbar/blob/main/PRIVACY.md` |

## Part 1 · Upload the update

If 0.1.1 was already uploaded, that's fine. This replaces it.

The signed file is `app/build/outputs/bundle/release/app-release.aab`. If it is missing, run Part 2 of the [first handoff](play-console-handoff.md#part-2--build-the-bundle).

1. Open **Test and release → Testing → Internal testing** and choose **Create new release**.
2. Upload the bundle. Check that it shows version code **3** and version name **0.1.2**.
3. Release name: `0.1.2 internal 3`
4. Release notes:

   ```text
   <en-US>
   New app icon, and a link to the privacy policy.
   </en-US>
   ```

5. With the owner's go-ahead, start the rollout to internal testing.

## Part 2 · Fill in the store page

Enter everything in [store-listing.md](store-listing.md): the text, icon, banner, five screenshots, category and contact email. Save it.

## Part 3 · Finish App content

Complete every item under **Monitor and improve → Policy and programs → App content**, using [Part 4 of the first handoff](play-console-handoff.md#part-4--answers-if-the-console-asks).

If the accessibility declaration asks for a video, stop and ask the owner to record it.

If the Console offers to send changes for review, tell the owner exactly what would be sent and wait for a yes.

## Report back

- Whether 0.1.2 is available to testers
- Anything the Console still marks as incomplete, word for word
- Anything sent for review

The phone can keep showing the old name or icon for a while after an update. Google says a new internal test can show temporary store details for up to 48 hours.
