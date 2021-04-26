# Dev
Android Stream player for all radio channels at http://24seven.fm

There are several things that needs to be corrected in order to get the App up and running again on Google Play. Most are formalities but my development environment has not been used and updated for many years and I'm getting all sorts of errors with my Java SDK libraries etc.

Most things are handled and it turned out I just needed to answer a bunch of questions for most of their requirements. Like is it for children, is it a news app etc.

These are the main concerns:

- Upgrade 3. party libraries for (32k aacPlus) - if available or even possible. Or maybe find a newer one.
- For this I have a test your internet method that I think some users has reported not working correctly and getting no sound. For what ever reason.
- A privacy declaration is required - I'm guessing a menuitem link in the settings should suffice. Read for details further down: 
- Remove the add block and all signs of Google Ads SDK
- Clean up the UI so it fits newer models
- Add media button controls for start, stop, next and previous station.

This is the email they sent me - well; some of it  :)

After reviewing your app, we found that it doesn’t qualify to use the requested permissions for the following reason(s):
Requested permissions do not match core functionality of the app
You declared Default Assistant handler (and any other core functionality usage while default handler) as the core functionality of your app. However, after review, we found that your app does not match the declared use case(s). Learn more about permitted uses and exceptions.
Please either:
• Make changes to your app so that it meets the requirements of the declared core functionality or,
• Select a use case that matches your app’s functionality

Missing runtime permissions
Your app needs to use runtime permissions for us to complete the review. Please update your app to target API level 26 or above. If you have non-compliant APKs in different tracks of the app releases section of your Play Console, please deactivate (for Internal Test track) or create an empty release (a release without any APKs) before submitting your app again.For additional guidance, please review the documentation on how to request app permissions.

Privacy policy link invalid
We were unable to verify your privacy policy because the link you provided does not work.
Please add or update your privacy policy and make sure it is available on an active URL, applies to your app, and specifically covers user privacy. Learn more about privacy policy requirements in the Developer Policy Center.
If the URL provided points to multiple privacy policies, please make any necessary external changes (within the app, your website, and the Play Store listing - as necessary) to point to one singular governing privacy policy. You must link to a privacy policy on your app's store listing page and within your app.

