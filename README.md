diary
==============================================================================

By [**Mani Afschar Yazdi**](https://diary.cafe)

------------------------------------------------------------------------------

diary is the **Java/HTML5/JavaScript** implemented in pure Java Spring/itext and JavaScript/CSS because of performance, purity of code, ease of developing and maintaining.

## Registration and password reset

Registration and password-reset links expire after 24 hours, can be used once, and are replaced when a new link is requested. Deploying this version invalidates links issued by earlier versions; users must request a new link. A successful password reset signs out remembered sessions.

## Location address details

Before deploying, apply `src/main/resources/db/location-address-details.sql` to the main database. If the `location` table does not yet have the `city` column from the preceding statistics change, also run `ALTER TABLE location ADD COLUMN city VARCHAR(255) NULL;`. These migrations are not applied automatically.

The `addressDetails` property in Location and Event API responses contains the complete address object returned by Nominatim, using its original field names, such as `road`, `house_number`, `postcode`, `city`, `state_district`, `state`, `country` and `country_code`. Fields vary by location and may be absent. The existing `address` is unchanged. Existing locations and new locations with coordinates are enriched in the background, at most once every 15 seconds; missing coordinates cannot be enriched. Failures are logged and retried. Nominatim receives the coordinates; no request is sent for locations without them. Run background enrichment on only one application instance (set `APP_LOCATION_ADDRESS_ENRICHMENT_ENABLED=false` on the others), and account for other applications sharing the same Nominatim usage limit.

## Event image dimensions

Apply `src/main/resources/db/event-image-dimensions.sql` before deploying; migrations are not automatic. The server calculates missing `width` and `height` values from original event images and videos in the background, one record every 15 seconds. Video dimensions account for display rotation. Missing or unreadable attachments are logged and retried after the remaining records have been scanned. Run the job on one application instance with access to the attachments; set `APP_EVENT_IMAGE_DIMENSION_ENRICHMENT_ENABLED=false` on other instances.

## Event media access

The web client loads event media through `GET /api/event/media/{imageId}/{original|thumbnail}` with the same authentication headers as other API requests. The contact must belong to the selected client and the event must belong to that client. For shared events, `GET /api/event/media/shared/{imageId}/{original|thumbnail}` accepts the existing share link in the `accessToken` header and checks that the link is valid and includes the event.

Successful media responses may be stored in a private browser cache for one hour, separated by contact, client and share token. During that hour cached media can remain available after logout, deletion, share expiry or access revocation, and can remain on the device after expiry. Media requests update the contact's last interaction at most once per minute; other authenticated requests retain their existing behavior.

The application still stores attachments under `attachments/PUBLIC`. Disable any web-server or proxy route that exposes this directory directly (including the old `/med/` route); otherwise those files remain accessible without the API's authorization checks. Deploy the updated server and web client together.

## Cordova mobile app

The same web client can be built into native iOS and Android WebView apps. Run `npm install` once, then use a simulator or connected device with:

```sh
npm run cordova:ios
npm run cordova:android
```

The iOS build requires Xcode and CocoaPods 1.16 or newer. Android requires Android SDK command-line tools, platform-tools, Android platform 36, and Build Tools 36.0.0. The app bundles the web UI but connects to the production backend at `https://diary.cafe` by default; override `DIARY_API_SERVER` when building for another backend.

## AI chat provider

The Spring AI provider for chat replies, text summaries, and image prompts is selected on the server with `APP_AI_CHAT_PROVIDER`: `GEMINI` (default), `GPT`/`OPENAI`, `HUGGINGFACE`, or `NONE`. For Hugging Face Inference Providers, configure:

```sh
APP_AI_CHAT_PROVIDER=HUGGINGFACE
APP_HUGGINGFACE_TOKEN=hf_...
APP_HUGGINGFACE_MODEL=google/gemma-2-2b-it
```

The token needs Hugging Face Inference Providers permission and must remain server-side. Actual image rendering still uses Google's Gemini image API; the selected Spring AI provider generates its prompt.

## Event hashtags

Apply `src/main/resources/db/event-hashtags.sql` to the main database before deployment; migrations are not automatic. Events accept comma-separated hashtags (letters, numbers, underscores and hyphens). Previously used manual hashtags remain available even after removal from an event. Search buttons combine selected hashtags as an AND filter with the text and rating filters.

Apply `src/main/resources/db/event-image-dimensions.sql` to the main database before deploying the image-loading skeleton update. New event image uploads store their dimensions for the frontend; existing images without dimensions continue to display but cannot show a correctly sized skeleton before loading.

At midnight server time, the existing AI chat service analyzes the note and average rating of events without hashtags and assigns 1–3 tags, using the event owner's manually used hashtags and the default vocabulary as guidance. Event notes, ratings and that vocabulary are sent to the configured AI service; its existing chat logging also applies. Failed or invalid responses are logged and retried on the next run. Run this job on only one application instance; set `APP_HASHTAG_AUTO_TAGGING_ENABLED=false` on the others, or on all instances to disable automatic tagging.

Optional outbound AI phone conversations use Twilio Programmable Voice and Gemini. Configure these server environment variables before enabling the feature:

- `TWILIO_ACCOUNT_SID`
- `TWILIO_AUTH_TOKEN`
- `TWILIO_FROM_NUMBER` (a voice-enabled Twilio number)
- `APP_VOICE_DESTINATION` (an authorized destination in E.164 format, for example `+49...`)
- `APP_VOICE_PUBLIC_API_URL` (the exact public HTTPS API base reachable by Twilio, including any routing prefix, for example `https://your-domain/rest/api`)

The logged-in user starts calls from the navigation's more menu and must confirm before dialing. Twilio callbacks require a publicly reachable HTTPS deployment; trial accounts may require the destination to be verified. The assistant identifies itself as AI. Conversation turns are held in memory only and are not recorded or persisted by this feature.

## iOS push notifications (APNs)

Remote push is currently enabled for iOS only. The native app registers directly with APNs; the Spring server sends notifications with Pushy over APNs HTTP/2. Android push is intentionally not enabled because it requires FCM or another push transport.

Before enabling pushes:

1. Create an Apple APNs authentication key and enable Push Notifications for the `com.jq.diary` App ID. Use provisioning profiles with the Push Notifications capability.
2. Apply `src/main/resources/db/push-notifications.sql` to the application database.
3. Configure these server environment variables. Keep the `.p8` file outside the repository:

```sh
APNS_AUTH_KEY_PATH=/secure/path/AuthKey_XXXXXXXXXX.p8
APNS_TEAM_ID=XXXXXXXXXX
APNS_KEY_ID=XXXXXXXXXX
APNS_TOPIC=com.jq.diary
APNS_SANDBOX=true
```

Use `APNS_SANDBOX=false` for App Store/production builds. The default is sandbox. On first sign-in, iOS asks the user for notification permission. The server sends alerts for new/updated events, participation changes, and once-only reminders about 30 minutes before an event. Device tokens are tied to the signed-in contact; signing out unregisters the current token. The existing contact notification preference is respected.
