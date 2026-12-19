# Arcile - Releases

> **Project:** Arcile
> **Version:** 2.6.0
> **Last Updated:** 2026-12-19

| Version | Release Date | Key Focus |
| :--- | :--- | :--- |
| [v2.6.0](#v260) | 2026-12-19 | Material 3 Expressive across the app, real themes with light and dark, settings search, pinned files, tablet layouts, and archives inside archives |
| [v2.5.0](#v250) | 2026-11-08 | OnlyFiles becomes a full private workspace, with clearer settings, safer recovery, and lighter background work |
| [v2.2.0](#v220) | 2026-10-04 | Expanded music library, integrated playback and lyrics, faster browsing, and safer file recovery |
| [v2.1.0](#v210) | 2026-08-28 | Adaptive workspaces, unified viewer actions, precision audio editing, safer storage cleaning, and conflict dialog refinements |
| [v2.0.5](#v205) | 2026-08-21 | Responsive navigation, focused Root access, richer file opening and sorting, complete activity history, and surrounding-aware media controls |
| [v2.0.0](#v200) | 2026-08-13 | Provider-aware Root and Shizuku workflows, refined video playback, clearer documentation, and compatible platform updates |
| [v1.9.0](#v190) | 2026-08-09 | Customizable workspaces, complete search and viewer controls, safer file operations, faster storage tools, and release reliability |
| [v1.8.0](#v180) | 2026-08-02 | Category UI parity, native PDF and document tools, Markdown editor, dual browser workspaces, and unified audio playback |
| [v1.7.0](#v170) | 2026-07-26 | Complete audio library and background player, PowerRename, split APK installation, richer video controls, and consistent media workflows |
| [v1.6.0](#v160) | 2026-07-23 | Encrypted OnlyFiles vaults, native video browsing and playback, visual storage insights, and refined Trash interactions |
| [v1.5.0](#v150) | 2026-07-13 | Independent feature ownership, safer file workflows, viewer and sharing reliability, plugin distribution, and navigation fixes |
| [v1.2.0](#v120) | 2026-06-21 | Activity history, backup/restore, refresh reliability, Save-to-Arcile durability, Gallery/Viewer polish, and navigation fixes |
| [v1.1.0](#v110) | 2026-06-14 | Storage Cleaner enhancements, Room-backed cache database, and immersive Media Viewer |
| [v1.0.0](#v100) | 2026-06-07 | First Stable Release - v0.8.0 through v0.9.9 plus final stable hardening |

---

# v2.6.0

**Release Date:** December 19, 2026

Arcile v2.6.0 is a top-to-bottom polish of the whole app on Material 3 Expressive. It adds seven real themes with light and dark versions, custom and photo themes, settings search, pinned files in a tabbed Quick Access page, tablet and foldable layouts, archives inside archives, a labelled storage map, and a redesigned onboarding. The rest is hundreds of small fixes to wording, alignment, motion, and behavior across every screen.

## Added

### Themes And Appearance
- **Named themes:** Catppuccin, Rosé Pine, Gruvbox, Solarized, Everforest, Dracula, and Tokyo Night, each with its official light and dark versions that follow Light, Dark, and System.
- **Theme accents and dark styles:** Each named theme keeps its own accents and dark styles, such as Mocha or Frappé.
- **Pure black for every theme:** Black backgrounds that keep each theme's tint in its cards.
- **Custom themes:** Saved and named, started from the current colors, a photo, or scratch, with Edit, Duplicate, and Delete on long press. They follow Light and Dark with a matching version of their background.
- **Custom accent:** Pick any color as the accent for the Default theme.
- **Live preview:** Appearance shows Home, Browse, and the Usage Map in the current theme at this device's size, including tablet and foldable layouts.
- **Harmonized categories:** Named themes color file categories and statuses from their own palette when Harmonize is on.
- **Smooth theme changes:** Themes ease in, or apply at once with animations off.

### Settings
- **Settings search:** Find any setting by name and jump straight to it, highlighted.
- **Second pane start:** Choose whether the second pane opens Storage, the same folder as the first, or a folder of your choice.
- **Now playing button:** A setting to hide it.

### Quick Access
- **Pinned files and folders:** Pin or unpin any file or folder from a selection in Browse. Pins go to Quick Access, and Home shows only what you switch on.
- **Tabbed page:** Folders, Files, and Home Screen tabs. Files show size and date, can be sorted by name, date, or size, searched, and say when a pinned file is no longer there.

### Large Screens
- **Tablet and foldable layouts:** Unfolded foldables and tablets get their own layouts instead of stretched phone pages.
- **Two-column Home**, and Settings and the cleaner show their list beside the open page.
- **Side-by-side panes:** The storage map sits beside its folder list, the audio queue beside Now Playing, and photo and video details beside the media while videos keep playing.
- **OnlyFiles settings** in two columns, sheets that open as dialogs, and a navigation rail that expands to show labels.

### Archives
- **Archives inside archives:** Open in place and extract to a chosen folder.
- **Files inside archives:** Open in Arcile's viewers or another app.
- **Open with:** An archive that can't be read offers to open in another app, and locked archives offer to enter the password again.

### Storage And Cleaning
- **Labelled usage map:** Rings show folder names, with a menu to hide them. Holding a breadcrumb opens that folder in Browse, and tapping a folder opens it.
- **Swipeable dashboard:** Storage Dashboard tabs swipe and spring between Summary and Usage Map.
- **More of your storage explained:** The dashboard lists Trash Bin and System & Inaccessible Data under Other.
- **Undo ignore:** Ignoring a file in Clean Junk can be undone, and Cleanup Risk shows each risk as its list chip.
- **Vault cleanup:** The vault health check names damaged or missing files and can clean up leftover data.

### Files And Viewers
- **One folder picker:** Used by Save to Arcile, OnlyFiles, Trash restore, Quick Access, and search filters, with breadcrumbs, New folder, and free space.
- **Restore anywhere:** Trash restores can go into any folder.
- **Pull to rescan:** Pulling to refresh in a folder rescans it, so files copied in by other apps appear in categories and recent files.
- **Search locations:** Search results show the folder each one is in, and Trash search matches where an item came from.
- **Shared viewer menu:** Viewers offer the same grouped file menu as a selection.
- **More files open:** Files with no extension, such as README, open in the editor when they read as text, and texts too large to edit open read-only.
- **Video subtitles:** Turn on embedded subtitles from the player menu.
- **More image types:** TIFF, AVIF, and DNG appear in Images.
- **Category actions:** Open as and Send to OnlyFiles in Docs, APKs, Images, Videos, and Audio selections.
- **Copyable details:** Property values can be selected and copied.
- **Paste into empty folders:** An empty folder offers to paste when something is copied.
- **Retype vault passwords:** A wrong vault password can be retyped in the unlock dialog.

## Changed

### Design
- **Material 3 Expressive everywhere:** Connected rows and option groups, shape-changing buttons, expressive switches, menus with their own tone and labelled groups, wavy progress, and the expressive loading indicator.
- **One dialog style:** Tonal confirm, red for anything destructive, and one button style across every dialog.
- **Large top bars:** Activity, Quick Access, the cleaner, the storage dashboard, the audio editor, the archive viewer, and the OnlyFiles picker have a large top bar that collapses on scroll.
- **Tinted selection bars** that close with an X, and selected rows that change shape.
- **Tinted icons:** Category circles take their category's color, and icon circles take the tint of what they sit on.
- **Title Case** for page, section, dialog, and empty state titles; sentence case for buttons and options; shorter wording throughout.
- **Connected choices:** Archive compression, size units, batch rename options, scope and case, and the sleep timer are connected buttons; Open As lists file types as rows with icons.
- **Toggle rows** switch from anywhere on the row, and dropdowns are as wide as their field.
- **Audio mini player** ring is wavy while playing and flat when paused, and plugins follow the wallpaper colors.
- **Empty states** use expressive shapes that stay inside their card.

### Onboarding
- **Redesigned onboarding:** Highlights at a glance, then appearance, access, and backup on one page. The main button asks for storage access until it's granted.

### Appearance
- **Mode tiles:** System, Light, Dark, and OLED are one-tap tiles; OLED is now the Pure black switch, and an existing OLED setting carries over.
- **Appearance page:** Mode, preview, and accent first, then Default, the named themes as miniature Arcile screens, and your own themes.
- **Official colors:** Dracula's light version is the official Alucard, and Tokyo Night uses its official colors.

### Home And Browse
- **Home categories** are ordered by size and slide when sizes change.
- **Category selections** use Browse's header, toolbar, and menu, and category rows match Browse rows.
- **Home storage card** opens its storage root.
- **Rows:** Docs rows drop the extension line, PDFs show as a page, image and video rows show their date, and grids line up with the page edges.
- **Grid sizes:** More than one column count on every phone.
- **Search** shows "Search in" the current folder or archive; storage filter chips appear only with more than one storage.
- **Properties:** Shows the folder an item is in, uses plain labels, and is called Properties in every viewer.
- **Dates and times** follow one format in lists, viewers, Trash, and conflicts.
- **Small details:** Grid view shows dates without the time, small storage shares read "<1%", sorting by file count appears only for folders, and Undo messages stay on screen longer.
- **Selection menu** is grouped, with its own icon for Open as; the delete dialog lists the files and folders it removes; Rename confirms with the new name.
- **Recent files** on Home open their menu on long press; playing a song from a folder opens the player.
- **Paths:** Quick Access, Activity, Recent Files, and Trash name Internal Storage instead of showing storage paths, and the folder picker names storage roots.
- **Single-column pages** center at a readable width on large screens.

### Archives
- **Extract archive:** Replaces Extract here and opens the options; Create archive suggests a free name and offers each TAR format once.
- **Passwords** submit from the keyboard and flag a wrong password before opening the file.
- **Extraction conflicts** offer Cancel extraction, and skipped files are counted.
- **Unreadable archives** hide search and sort; a finished archive or extraction shows a success check.

### Viewers And Players
- **Viewers** hide the system bars with their controls, and PDF controls float on pills.
- **Video fit modes** are Fit, Zoom, and Stretch, named on screen when changed; subtitles stay readable when zoomed.
- **Mini player** shows only in Audio; other pages show a now-playing button in the top bar.
- **Read-only Markdown** switches to Source instead of showing a pencil.
- **Media details:** Back sits inside the info pill in the image and video viewers, capture dates follow the app's date format, aspect ratios read as common ratios like 16:9, camera names don't repeat the make, coordinates are rounded, and missing audio tags are left out.
- **Text editor** stats read "2 lines • 4 words • 34 characters", and it no longer announces a save the title already shows.
- **Unplayable videos and unreadable images** show a short title; video player errors and seek feedback are rounded.

### Tools
- **Batch rename** runs in the progress pill with Cancel and Undo, appears in Activity, and shows the new names first.
- **Clean Junk:** Move to Trash uses the shared delete dialog with high-risk files first; rows show size beside the name; duplicate sets keep the oldest copy; Select all leaves one copy of each duplicate and the newest of each version; changed results read "Out of date".
- **Trash Bin:** Sorts without day headers unless sorted by deletion date, shows folder sizes, and names a restored conflict "name (1)".
- **Activity:** Reopening a folder moves it up instead of adding it again.
- **OnlyFiles:** A new folder vault goes in its own folder, the vault list shows where, and backups start named after their vault.
- **More OnlyFiles:** Add existing vault and Restore backup accept only a vault folder, selections count what is inside folders, renaming keeps a file's date, exports keep the file's date, vault messages sit above the toolbars, and vault items in the Trash read "From OnlyFiles".
- **More Clean Junk:** `.nomedia` files need review, Empty Folders skips Android's standard folders, Ignored Items has its own icon, Filename Versions and Marker Files have their own icons, versions list newest first, and dates follow the locale.
- **More Trash Bin:** Properties use plain labels, selections show their size, Restore says where an item goes, and Empty Trash uses the shared delete dialog.
- **Activity** no longer records visits to Home or to Activity itself, and Clear confirms in red.
- **Save to Arcile** follows the app theme and opens at the default folder.
- **Rows:** Trash and Activity rows are centered, Home category tiles grow with the font size, and Quick Access names Root briefly.

### Settings
- **Full pages:** File Opening is a full settings page with extensions in an even grid.
- **Backup and restore** dialogs are shared by Settings and setup, name the saved file, and list only the parts that failed or reset.
- **Restart now** reopens Arcile instead of closing it.
- **Shorter descriptions**, and descriptions that only repeated their options are gone.
- **Accent colors** have a See all button, settings backups are named with the date, and the thumbnail cache shows only memory size when nothing is on disk.

## Improved

- **Calmer motion:** New pages slide a short way and settle without bouncing; the page underneath recedes, dims, and blurs; swiping between Home and Browse settles without wobbling.
- **Reduce Motion** applies to nearly every animation.
- **Haptics:** Taps give a light click, and buttons and toolbar actions give a tap haptic.
- **Faster lists:** Scrolling no longer redraws every visible row, and changing folders no longer fades through blank.
- **Faster Quick Access:** Folders opened from Home load while the page slides in.
- **Faster audio editing:** Waveforms decode faster, shortest file first.
- **Readable text:** Long file names wrap at underscores, dashes, and before the extension; text counts use digit grouping; Recent Files names stay readable over light thumbnails.
- **Keyboard-friendly dialogs:** Typing dialogs fit above the keyboard in landscape, and the delete dialog scrolls.
- **Line endings:** The text editor keeps Windows or classic Mac line endings when saving.
- **Updated libraries:** Android Gradle Plugin 9.5.3, KSP 2.3.15, Hilt 2.61, Lifecycle 2.11.1, DataStore 1.3.0, Material 3 1.5.0, and Bouncy Castle 1.87.

## Fixed

### Files And Browse
- **Folder sizes** refresh right after an extraction, folder search results show their size instead of calculating forever, and Android/data shows "Size unavailable".
- **Extracting** to a new folder no longer merges into an existing folder with the same name.
- **Paste conflicts** call files identical only after comparing their contents.
- **Names with several dots**, like "Wait...mp3", can be created and renamed.
- **Browse's top bar** no longer sticks collapsed after changing folders, and the last row is no longer hidden behind the new button.
- **The second Browse pane** loads without being tapped first.
- **Back** from an archive opened from a category returns to the category.
- **Recent files** no longer list files inside the Trash.
- **Copy results** count skipped files, and closing Properties or cancelling a rename keeps the selection.
- **Returning to a list** no longer scrolls it when the item is already in view; re-sorting or adding an item at the top scrolls to the top.
- **Lists after saving:** Docs and category lists show new sizes and dates after a text file is saved.
- **Small glitches:** A folder opened from a scrolled list shows its title expanded, the clipboard pill shows its full text, empty folders say "Empty", long folder names in tabs end in an ellipsis, right-to-left names are no longer cut short, and Select all is hidden on the gallery folder list.
- **Pressing Enter** in a dialog no longer jumps to Home.
- **Arcile's own `.arcile` folder** no longer appears in folder pickers.

### Home And Onboarding
- **Onboarding** no longer skips itself after going back to its first page.
- **Utilities** open in the saved order without reshuffling.
- **The storage legend** waits for the category scan instead of counting everything as system data.
- **Home rows** no longer switch to Browse when swiped past their end, and Home sections no longer pop in after launch.
- **The welcome logo's** shapes spin behind it instead of drifting aside.
- **Narrow phones** show the selected size in category selections.

### Viewers
- **A PDF that fails to open** keeps its file menu, and the PDF viewer's first page no longer sits under the status bar.
- **Damaged archives and packages** say they can't be opened instead of looking empty.
- **Opening a video** while music is loaded no longer crashes the app.
- **The text editor** no longer flashes grey when it opens.
- **The video player** keeps its controls up while its menu is open.
- **Archive Properties** count files in selected folders and close with OK.
- **Opening Settings** from Home animates instead of cutting.

### Tools And Settings
- **Deleting permanently** from the Trash Bin toolbar asks first.
- **Filename Versions** follows its excluded names and locations.
- **Changing one cleaner's rules** or ignoring a file no longer clears every cleaner's saved results.
- **A custom theme** no longer crashes when its hex field is emptied, and cards on a black custom background no longer vanish.
- **Files exported from a vault** appear in categories and Recent Files right away, and vault thumbnails stay out of the shared thumbnail database.
- **Trash** no longer claims files are deleted after 30 days.
- **A missing vault file** is reported once, and editing vault folders no longer leaves unused data behind.
- **Export conflict cards** no longer show a divider or a made-up path.
- **Light theme:** Storage rows no longer vanish, and the text editor's loading indicator shows.
- **Layout:** Tablet recent file cards no longer grow huge, top bar buttons match the search field, rows and section titles line up on one edge, and page bars are no longer pushed up by the mini player or hidden under the gesture bar.
- **Touch:** Long press no longer buzzes twice in gallery and category lists, a disabled cleanup row dims its icon, the selection menu button stays visible over a fully selected list, and choice buttons in dialogs no longer look like holes in dark themes.
- **Vault pull to refresh** uses the expressive indicator.
- **Translations:** Date presets, storage groups, APK install status, photo and archive details, cleaner time left, audio editor steps, and Trash group labels can be translated.

## Removed

- **Network state permission:** Arcile now asks for no network access at all.
- **The unused saved search name** field in search filters.
- **The storage intro card** in Settings; each storage type describes itself in one line.
- **Disabled reclassify buttons** on internal storage.

---

# v2.5.0

**Release Date:** November 8, 2026

Arcile v2.5.0 turns OnlyFiles into a complete private workspace that uses the same viewers, players, and file tools as the rest of Arcile. Vault settings, menus, and messages are simpler, interrupted transfers recover more safely, and the app does less work in the background.

## Added

- **Arcile's tools inside vaults:** Gallery's image viewer, the video, PDF, and music players, the archive screen, and Browser's selection, clipboard, conflict review, and transfer details all work in OnlyFiles.
- **Archives in vaults:** Browse, create, and extract ZIP and 7z archives (with passwords), TAR, TAR.GZ, TAR.BZ2, TAR.XZ, GZIP, BZIP2, and XZ without writing unencrypted temporary files.
- **Vault music:** Play vault tracks in the full player with cover art, queue, lyrics, speed and pitch, sleep timer, and visualizer. Edit MP3 and FLAC details and artwork, and trim, extract, or combine tracks.
- **Undo in vaults:** Undo creating, renaming, moving, pasting, importing, and moving files in or out of a vault when nothing has changed since.
- **Backups:** Create encrypted vault backups and restore them as separate vaults.
- **Moving files in and out:** Send Browser selections to a vault as a copy or move, move local files in once their encrypted copies are checked, move vault items to Trash, print vault PDFs, and install APKs from a vault.
- **Workspace tabs:** Keep separate folders, searches, and scroll positions open inside a vault.
- **Folder icons and item details:** Choose Plain, Special, or App folder icons, and which details (count, size, date, time) appear under file and folder names.

## Changed

- **OnlyFiles menus:** Long-press a vault for its options. Pinned vaults have their own section, and the vault menu keeps folder actions in a short list with Lock, hidden files, and workspace tabs as icons.
- **Settings pages:** OnlyFiles settings and each vault's settings open as full screens. Choose how long a vault stays open after you leave Arcile with connected buttons: Now, 30 sec, 1 min, or 5 min.
- **Passwords:** Switch keyboards with an ABC / 123 toggle. Short passwords and PINs work everywhere through one "Use it anyway" switch.
- **Health check:** Results say "All good" or "Needs attention", list each problem with an icon for how serious it is, and offer recovery when needed.
- **File picker:** Choose files, folders, and backup locations on a full screen that stays steady while moving between folders, with floating actions.
- **Switches:** Every switch in the app uses the same expressive style and is announced as a switch by screen readers.
- **Clearer text:** OnlyFiles warnings, prompts, errors, and settings are shorter and plainer.
- **Battery and speed:** Folder sizes cost less to calculate and stop when you leave a folder. Changes made by other apps are handled once when you return to Arcile. Viewers, thumbnails, music position saves, the gallery, paused videos, and empty screens all do less background work.
- **Text editor:** Saving no longer reads the whole file back.
- **License:** Arcile is now under the Tremors Source License (TSL) Version 2.0.

## Fixed

- **Recovery:** Interrupted imports, pastes, and exports resume after unlocking, and retries survive restarts.
- **Video notifications:** A video opened from another app reopens when you tap its notification.
- **Cancelling:** Cancelling an action or leaving a screen no longer shows an error.
- **Translations:** 23 labels in the APK installer, batch rename, accent preview, storage cards, and video viewer can now be translated.
- **OnlyFiles startup:** Opening OnlyFiles no longer flashes the empty screen before your vaults appear.
- **Archive folders:** Folders inside archives show their size instead of calculating forever.
- **Vault transfers:** Copy and cut survive switching vaults, viewers refresh after renaming or saving, and Move Out keeps a folder in the vault when any of its files is skipped.

## Removed

- **Folder pins in vaults:** Pinning is now only for vaults on the OnlyFiles screen.
- **Unused code:** Unused screens, dialogs, and 192 unused strings.

---

# v2.2.0

**Release Date:** October 4, 2026

Arcile v2.2.0 expands the music library and player, improves browsing responsiveness, and makes interrupted file operations safer.

## Added

- **Audio collections:** Albums, Artists, and Playlists pages, with artwork, track lists, song counts, and related artist albums.
- **Playlists:** Create, rename, delete, and reorder playlists, and add selected songs.
- **Listening history:** Recently played and Most played views, history reset, and saved favorites carried over from earlier versions.
- **Music details:** Edit tags and artwork in supported audio files, with clearer fields, listening and file information cards, and a recovery copy during writes.
- **Lyrics:** View and edit plain or timed lyrics inline or full screen, follow playback, seek by line, adjust timing offsets, and save lyrics beside the song.
- **Playback tools:** Edit queues, save them as playlists, set a sleep timer, and adjust volume, speed, and pitch with finer controls and speed presets.

## Changed

- **Audio browsing:** Choose an opening page, save separate layouts and sorting, and see artwork and track details. Songs sort alphabetically by default.
- **Library updates:** Refresh Audio when files change, remember the Music only filter, and update search results more smoothly.
- **Player layout:** Integrated mini and full players with themed controls, animated transitions, and layouts that fit short screens. Tap or swipe to expand, or swipe up for the queue.
- **Player access:** Keep Audio navigation and the mini player aligned while scrolling, tap artwork to play or pause, return from the notification, and open external audio full screen.
- **Playback preferences:** Restore the queue and position paused after relaunch, and remember the visualizer setting, off by default.
- **Home loading:** Show saved recent files and category totals immediately, refresh quietly, and keep categories ranked with a multicolor storage indicator.
- **Folder loading:** Show browser contents sooner and retain saved folder sizes during refreshes and failed scans, with clear pending or unavailable states.
- **Settings:** Focused pages, compact choices, and connected storage volumes with classification and temporary-file cleanup controls.
- **File opening:** Choose which supported and plugin file extensions open in Arcile, with custom extension exclusions.
- **File presentation:** Easier renaming that preserves extensions and selections, compact accessible paste status, matching APK and Documents grid sizes, and translatable file labels.
- **Text editor panels:** Opaque controls and a compact, scrollable information card with an accessible close button.
- **Labels:** Gallery groups are called Folders, and generated random files are called Synthetic Files.

## Fixed

- **Compact layouts:** Fix narrow-screen Appearance crashes and keep collapsed app-bar titles visible without blocking scrolling.
- **Browser entry:** Resume the remembered folder when swiping into Browser; storage shortcuts open their selected root.
- **Safe transfers:** Interrupted moves and Trash operations retain verified files and recovery information after cancellation or restart, while protecting new or changed source files.
- **File replacement:** Preserve existing destinations when replacement fails, and retain verified replacements when old-backup cleanup fails.
- **Restore Undo:** Undo the files actually restored, including renamed conflicts and partial restores, while keeping files changed afterward.
- **Vault moves:** Retain skipped files and folders during merged moves, report partial completion, reject oversized operations safely, and recover older interrupted transactions.
- **Biometrics:** Keep vault authentication responsive, handle cancellation, and prevent pending authentication from reopening a locked vault.
- **Text saving:** Preserve recovery drafts during failed saves, offer recovery when a document differs from its draft, and retain edits across rotation.
- **Text editing:** Fix reversed Markdown selections and Undo/Redo. Limit documents to 4 MiB, bound editing history, and retain oversized recovery drafts with clear feedback.
- **Viewer startup:** Preserve active file operations and temporary files when opening standalone viewers.
- **Audio stability:** Keep artwork and filters matched to visible songs, clear Copy/Cut selection, and remove queued tracks in playback order while preserving paused playback or clearing an empty player.
- **Media rotation:** Keep image position after deletion and rotation, choosing the next image or the previous at the end. Vault videos survive rotation and close when backgrounded.
- **APK installation:** Clear stale confirmation messages, retain progress through rotation, and report final results accurately.

## Removed

- Genres navigation and per-song overflow buttons in Audio. File actions remain available through selection.

---

# v2.1.0

**Release Date:** August 28, 2026

**Previous public release:** v2.0.5

**Development range included:** v2.0.6 through v2.1.0

**Known issues & roadmap:** Track active issues and ongoing engineering tasks in [TASKS.md](TASKS.md).

Arcile v2.1.0 introduces adaptive workspaces for large screens and foldables, unified file actions across native viewers, precision audio editing, smarter storage cleaning, and on-device update discovery.

## Highlights

- **Adaptive Multi-Pane Browsing**: Automatic dual-pane navigation on tablets and foldables, with compact swipe navigation on phones.
- **Unified Viewer Actions**: Rename, copy, move, delete, share, open-with, archive, and view properties directly within media viewers and OnlyFiles vaults.
- **Precision Audio Editor**: Trim, extract, remove sections, and combine tracks with zoomable waveforms, millisecond controls, and looped previews.
- **Safer Storage Cleaner**: Long-press selection, filename-version cleanup, full duplicate comparisons, and strict OnlyFiles vault protection.
- **Streamlined Conflict Resolution**: Compact file comparison cards with circular thumbnails, single-row metadata, and side-by-side action buttons.
- **Signed Update Discovery**: Check for signed Arcile and plugin updates on-device with rate-limited notifications.

## What's New Since v2.0.5

### Adaptive Workspaces & Browsing

- **Large-Screen Layouts**: Automatic dual-pane browsing and persistent navigation rails on tablets and foldables that adjust dynamically to window resizing and fold postures.
- **Folders-First Sorting**: Persisted preference to keep folders grouped above files across all sort and search views, with optional subfolder inheritance.
- **App-Matched Folder Icons**: Opt-in toggle to display recognizable app and category icons on supported media and system folders.
- **Refined Grid Sizing**: Snapped grid columns to discrete window density steps and preserved cached folder statistics during background refreshes.

### Viewers & Conflict Resolution

- **Complete In-Viewer Actions**: Full set of file management actions across image, video, PDF, audio, and archive viewers respecting read-only and vault boundaries.
- **Redesigned Conflict Dialogs**: Streamlined layout with round thumbnails, single-line metadata, and side-by-side action buttons for quick resolutions.
- **Smooth Gesture Handling**: Consistent touch slop, direction locking, and velocity curves across swipes, viewers, and dismissible feedback cards.

### Storage Cleaner & Protection

- **Predictable Selection**: Browser-style long-press multi-selection replaces checkboxes, keeping your position on the current screen after deletion.
- **Filename-Version Families**: Smart grouping for semantic versioning, duplicate suffixes, and APK variants without automatic preselection.
- **Vault & System Safety**: Completely excludes OnlyFiles vaults and ignored folders from cleanup scans to prevent accidental data loss.

### Audio Editing & Performance

- **Waveform & Range Controls**: High-precision waveform editor supporting M4A, AAC, WAV, Opus, Ogg, and WebM audio formats.
- **Non-Destructive Workflows**: Stream-copy exports, multiple trim ranges, middle-cut, and track merging with metadata retention.
- **Reliability & Updates**: Secure on-device update verification, hardened vault transitions, and general performance optimizations.

---

# v2.0.5

**Release Date:** August 21, 2026

**Previous public release:** v2.0.0

**Development range included:** v2.0.1 through v2.0.5

**Known issues & roadmap:** Track active issues and ongoing engineering tasks in [TASKS.md](TASKS.md).

Arcile v2.0.5 simplifies storage access, makes navigation and text dependable across screen sizes, completes activity history, expands browser opening and sorting controls, and gives image, video, and audio navigation better awareness of surrounding files.

## Highlights

- Use Android storage access consistently without the removed Root and Shizuku provider workflows.
- Reach the limited standard-Android Root Storage browser only through Home Quick Access, keeping it separate from the Home storage summary and Add Tab menu.
- Move through enabled Browser tabs before crossing workspace panes with content swipes, or swipe the app bar to switch panes directly.
- Open selected files explicitly as images, videos, audio, documents, archives, text, or other files, and sort folder-aware views by most or fewest contained files.
- Hold and drag image or video thumbnail strips for fast navigation, and keep audio playback queues aligned with the visible category order and surrounding tracks.

## What's New Since v2.0.0

### Storage and Browser navigation

- Removed optional Root and Shizuku access and their provider-specific services, routing, and operation overhead; Arcile now uses Android storage access throughout.
- Kept Root Storage paths distinct from normal volumes across browser titles, tabs, pinning, history, and restoration while limiting its entry point to Home Quick Access.
- Added direct Add Tab choices for Internal Storage, SD cards, and USB drives, plus settings for Browser tabs, the preferred Home or Browse start page, last-folder restoration, and compact Browser app bars.
- Made content swipes traverse enabled tabs before moving between panes, retained direct pane switching from the app bar, and shared Browser app-bar state across tabs and dual panes.
- Added pinch-to-resize Browser grids, corrected newest and oldest ordering across files and folders, and introduced Most Files First and Fewest Files First folder sorting.

### Responsive interface and activity history

- Prevented selection summaries, page titles, Browser tabs, segmented controls, and sort labels from clipping on compact screens or with large text.
- Added expanded-to-collapsed app bars across Settings and compatible secondary pages, with a preference to keep supported app bars compact.
- Expanded Activity into a dated timeline for visited pages, opened files and folders, and file operations, with a master recording switch that preserves existing history when disabled.
- Made feedback messages swipe-dismissible with clearer icon and action containers, consolidated duplicate property details, and simplified the splash screen to Arcile's vector foreground mark.

### File opening, updates, and media

- Added explicit Open As choices for image, video, audio, document, archive, text, and other file handling.
- Improved in-app APK update installation with unknown-source permission recovery and clearer self-update guidance.
- Restored a visible video back action, prevented notification-shade swipes from triggering player gestures, and fixed black protected-video playback.
- Moved image and video thumbnail strips vertically in landscape, centered the active item, respected safe display edges, and added hold-and-drag fast scrolling.
- Preserved visible audio-category ordering in playback queues so previous and next actions remain aware of surrounding tracks.

---

# v2.0.0

**Release Date:** August 13, 2026

**Previous public release:** v1.9.0

**Development range included:** v1.9.1 through v2.0.0

**Known issues & roadmap:** Track active issues and ongoing engineering tasks in [TASKS.md](TASKS.md).

Arcile v2.0.0 completes provider-aware file management across Normal Android, Root, and Shizuku access, significantly refines video playback, and makes the project's user and developer documentation easier to navigate.

> [!CAUTION]
> **Root and Shizuku limitations:** Root support has not been tested on a rooted device and should be treated as unverified. Shizuku does not provide unrestricted root access, so it cannot access every filesystem location or perform every privileged operation; availability may vary by device and Android version.

## What's New Since v1.9.0

### Root, Shizuku, and Normal Android access

- Choose Automatic, Root, Shizuku, or Normal Android access during onboarding or later in Settings, with live readiness, identity, reconnect, permission, and fallback controls.
- Browse, search, inspect, rename, copy, move, delete, shred, archive, analyze, clean, preview, edit, open, and share files while preserving their selected storage-provider identity.
- Transfer files safely between access providers with staged publication, conflict handling, cancellation cleanup, partial-failure reporting, and interruption recovery.
- Keep system and virtual filesystems read-only, with a separate Root-only safety opt-in for protected app-data writes.
- Preserve the active folder and interface state when access disappears, then recover through an explicit reconnect or Normal-access action.

### Protected media, archives, Trash, and storage tools

- Preview images, videos, audio, PDFs, APK details, thumbnails, and metadata through expiring protected content grants without exposing storage paths.
- Keep gallery video order and thumbnail position intact, retain the cached thumbnail until the next video renders, and keep titles clear of display cutouts.
- Continue ordinary video playback only when Arcile moves to the background, with media notification controls and a Close player action; protected playback still closes on backgrounding.
- Pinch to zoom and pan video, scrub quickly or precisely in either direction without losing the controls, tap the duration to switch between total and remaining time, and see the active fit, zoom, or fill mode.
- Keep brightness, volume, and metadata gestures clear of Android navigation edges, and restart the control timeout after every interaction.
- Get a more useful image-decoding error when an image is damaged, unsupported, or temporarily inaccessible.
- Create, browse, and extract supported archives in protected locations while retaining backend identity through foreground work and restarts.
- Move supported protected files to same-volume Trash, keep disconnected items visible, and restore only after the original provider is ready.
- Run explicit folder-scoped usage maps and cleaner scans with bounded traversal, verified duplicate detection, partial-result warnings, and provider-safe cleanup.

### Documentation, community, and platform maintenance

- Replaced the README's developer sections with a comprehensive user-facing feature guide and moved build, structure, stack, signing, testing, and release details to `DEVELOPMENT.md`.
- Added the Discord community link and expanded credits across the README, website, and in-app license screen.
- Standardized Root actions on the Android icon, named primary storage “Internal Storage,” and explained the difference between OnlyFiles quick and full health checks.
- Updated compatible Android, Kotlin, Compose, Hilt, KSP, Media3, security, and test dependencies while keeping Gradle 9.5.0, Coil 2, and stable MaterialKolor 4.
- Synchronized app metadata to `versionName` `2.0.0` and `versionCode` `200`.

---

# v1.9.0

**Release Date:** August 9, 2026

**Previous public release:** v1.8.0

**Development range included:** v1.8.1 through v1.9.0

**Known issues & roadmap:** Track active issues and ongoing engineering tasks in [TASKS.md](TASKS.md).

Arcile v1.9.0 makes the main workspace more personal, expands search and native viewer controls, overhauls Storage Cleaner navigation, and hardens large or interrupted file operations.

## What's New Since v1.8.0

### Customizable Home and Browser

- **Custom Home layout:** Show, hide, reset, and reorder Home sections while preserving Apply and Cancel behavior.
- **Accessible ordering controls:** Reorder Utilities, Quick Access items, and Home sections with consistent item-specific controls, immediate feedback, and keyboard or assistive-technology support.
- **Independent Browser tabs:** Keep separate locations, history, selection, search, and scroll position in each Browser workspace, with configurable tab visibility and ordering.
- **Landscape dual pane:** Optionally show both Browser workspaces side by side in landscape and return to the last-focused workspace in portrait.
- **Root Storage shortcut:** Opt into browsing and measuring system paths available through normal Android permissions, with honest access limits and protected-location feedback.

### Search, Viewers, and Media

- **Complete search experience:** Use the redesigned search and filters across Browser, Audio, Images, Videos, APKs, Documents, and archives, including reliable filter-only results and accurate empty states.
- **Expanded PDF tools:** Pinch to zoom, search native PDF text on supported Android versions, keep the screen awake, and print through Android.
- **Reliable media viewing:** Keep video immersive and awake, preserve viewer context, and lock encrypted OnlyFiles playback safely when Arcile leaves the foreground.
- **Responsive external opens:** Shared images, PDFs, videos, and audio now validate storage access away from the interface, with bounded waits and a retryable error state.
- **Localized presentation:** Audio Favorites and user-visible item counts now follow the selected language and locale-aware grammar.

### Storage Cleaner and File Safety

- **Full Cleaner pages:** Review every cleaner category on a dedicated page with pull-to-refresh, live progress, retained selections, duplicate comparison, settings, and reliable return state.
- **Faster Cleaner scans:** Reuse cached per-category results, show progress and ETA, and remove deleted or stale items immediately.
- **Safe cross-storage moves:** Keep a fully verified destination if source cleanup only partially succeeds, and retain exact cleanup state for a safe retry.
- **Safe deep folders:** Analyze and copy unusually deep directory trees without recursive stack growth, stop cycles, honor cancellation, and return bounded partial analysis when necessary.
- **Reliable large operations:** Store bounded bulk requests privately and hand Android services only a durable ID, preventing oversized Binder transactions and duplicate execution.
- **Temporary share access:** Release only the document permissions acquired by Save to Arcile after every terminal or interrupted path.

### Security, Performance, and Reliability

- **Private recovery state:** Keep operation and mutation recovery data out of backups, omit archive passwords, bound retention, and exclude vault locations from cloud backup and device transfer.
- **Safer archive extraction:** Enforce expanded-size, compression-ratio, cancellation, and free-space limits for GZIP, BZIP2, and XZ streams without leaving partial output.
- **Safer split-APK installs:** Bound package staging, extract only compatible APKs into unique temporary folders, and clean staging after completion or interruption.
- **Lighter background work:** Coalesce high-frequency transfer progress and remove recursive plaintext cleanup from the startup path while preserving exact final state and secure cleanup.
- **Usable date filters:** Keep date-range fields and actions reachable in short, landscape, large-text, and keyboard-constrained windows.

# v1.8.0

**Release Date:** August 2, 2026

**Previous public release:** v1.7.0

**Development range included:** v1.7.1 through v1.8.0

**Known issues & roadmap:** Track active issues and ongoing engineering tasks in [TASKS.md](TASKS.md).

Arcile v1.8.0 delivers full design and navigation parity across all file categories, introduces native PDF viewing and Markdown editing, adds a second independent Browser workspace, and unifies audio playback with smoother gestures and interactions.

## What's New Since v1.7.0

### Category Design Parity
- **Unified Category Experience:** All seven file categories (Images, Videos, Audio, Documents, APKs, Archives, and Vaults) now share the same polished floating navigation, list/grid views, fast scrolling, date grouping, search, and predictive-back motion.
- **Documents Library:** Added a dedicated Documents space with category-matched file and folder navigation, quick filters, and document preview tiles.

### Native Reading & Editing
- **Built-in PDF Viewer:** View PDF documents natively with smooth multi-page scrolling, quick page navigation, and pinch-to-zoom controls without leaving Arcile.
- **Markdown & Text Editor:** Create, edit, and format Markdown and plain text files with live preview, formatting shortcuts, source tools, undo/redo history, document stats, and automatic draft recovery.

### Dual Workspaces & Navigation
- **Two Browser Workspaces:** Swipe to open a second independent Browser workspace with its own location history, folder position, search, and selection state.
- **Per-Folder Memory:** Returning to any folder, category tab, or workspace now instantly restores your exact scroll and grid position.
- **Preferred Launch Screen:** Choose whether Arcile starts directly on your Home dashboard or Browser view.

### Playback & Interface Polish
- **Unified Audio Experience:** Merged mini and full playback into one seamless floating player with smooth expansion gestures, responsive artwork transitions, wavy seek rails, and notification playback controls.
- **Finished Operations:** Improved batch file operation feedback, progress tracking, and background notification management across all operations.

---

# v1.7.0

**Release Date:** July 26, 2026

**Previous public release:** v1.6.0

**Development range included:** v1.6.1 through v1.7.0

Arcile v1.7.0 introduces a complete device-audio experience with background playback, expands native media and package workflows, adds powerful batch renaming, and brings category screens and common file actions into closer alignment.

## What's New Since v1.6.0

### Audio Library & Playback
- **Dedicated audio library:** Browse device music through Songs and Folders pages with album artwork, search, sorting, grouping, fast scrolling, and saved list or grid layouts.
- **Complete audio file workflows:** Select tracks and folders to copy, cut, paste, rename, share, open with another app, create ZIP archives, delete, inspect properties, or reveal the containing folder.
- **Background playback:** Keep listening outside Arcile with branded Android media controls, reliable playback state, previous/next actions, seeking, shuffle, repeat, and an editable queue.
- **Connected mini and full players:** Move smoothly between the compact and expanded player with coordinated artwork motion, a persistent mini progress rail, wavy seeking, adaptive spacing, balanced transport controls, and direct queue access.
- **Consistent media categories:** Audio now follows the same loading, error, selection, clipboard, deletion, properties, and folder interaction patterns used by the Image and Video galleries.

### File & Package Workflows
- **PowerRename:** Batch rename files using search and replace, regular expressions, case changes, numbering, reusable presets, conflict previews, safe rollback, and one-tap Undo.
- **APK and split-package installation:** Inspect and install standard APKs or compatible `.apks`, `.xapk`, and `.apkm` sets with package previews, progress, cancellation cleanup, and downgrade guidance.
- **Safer everyday operations:** Improved batch-deletion progress and completion feedback, restored the last Browser location, repaired folder sharing through ZIP packaging, and kept unsupported file handoffs predictable.
- **Resilient archives and backups:** Unsafe archive entries are skipped without stopping valid extraction, and settings backups now include OnlyFiles preferences while excluding temporary operation data.

### Media, Cleaner & Interface Polish
- **More capable video viewing:** Added gesture controls, metadata, auto-hiding controls, drag-to-dismiss, resize modes, stable thumbnail strips, and configuration-safe playback.
- **Cleaner review improvements:** Refined item actions, ignore rules, ignored-item management, thumbnail-cache reporting, and storage summaries.
- **Expressive controls:** Standardized action sizing, dropdown surfaces, grouped settings, dynamic state indicators, and an interactive accent-color picker across compact and larger layouts.
- **Faster gallery navigation:** Improved scrollbar drag synchronization, reachability, activation feedback, and large-library navigation.
- **Clearer OnlyFiles controls:** Moved vault security, thumbnail-cache, grant-revocation, and security-disclosure actions into the OnlyFiles screen where they are easier to find.
- **Consistent system feedback:** Standardized background operation and active-grant notifications with Arcile branding, progress states, and tap-to-open behavior.
- **Honest plugin presentation:** Replaced unavailable placeholder rows with a focused empty state until compatible plugins are installed or available.
- **Updated project website:** Added compact repository and download statistics with total and latest release counts.

## Looking Ahead to v1.8.0

The Audio category will receive another UI and UX refinement in v1.8.0, and the remaining file categories will begin receiving the same broader overhaul. This work needs additional design and verification time, so v1.8.0 will arrive a little later than the recent release cadence.

---

# v1.6.0

**Release Date:** July 23, 2026

**Previous public release:** v1.5.0

**Development range included:** v1.5.1 through v1.6.0

Arcile v1.6.0 adds encrypted OnlyFiles vaults and a complete native video experience, then refines storage analysis, Trash, loading states, and media navigation across the app.

## What's New Since v1.5.0

### OnlyFiles Vaults
- **Private and portable vaults:** Create multiple encrypted vaults in app-private storage or Arcile-managed folders on internal, SD-card, and USB storage.
- **Daily file workflows:** Browse, search, sort, select, copy, move, import, export, share, and open encrypted content through guarded, cancellable operations.
- **Protected access and recovery:** Use optional biometric unlock, automatic foreground locking, screen-capture protection, encrypted media previews, health checks, and recoverable atomic changes.
- **Documented boundaries:** Vault cryptography, plaintext handoffs, backup guidance, and recovery limits are described in the [OnlyFiles format and security guide](arcile-app/docs/ONLYFILES_FORMAT_AND_SECURITY.md). OnlyFiles remains unaudited software.

### Native Video Experience
- **Video gallery:** Browse videos and albums with search, timeline grouping, sorting, view controls, selection actions, and stable thumbnails.
- **Shared native viewer:** Browser, Recents, Trash, external opens, and OnlyFiles use one Media3 viewer with sibling paging, seeking, tracks, subtitles, speed, repeat, resize, favorites, sharing, and source-aware file actions.
- **Large-library reliability:** Playback loads the selected item first and resolves neighboring media lazily for responsive opening and navigation.

### Storage, Trash, and Interface
- **Capacity-aware storage map:** Visual rings distinguish free space, system data, and accessible files, include complete folder accounting, and reuse scanned sizes for instant drill-down.
- **Clearer map navigation:** The responsive, theme-adaptive map and grouped list share highlighting, touch-shaped feedback, accessible path navigation, and direct reset behavior.
- **Focused Trash actions:** Media previews open directly, filenames expose applicable actions, and single-item restore uses a clear confirmation while preserving safe recovery behavior.
- **Consistent motion:** Expressive loading states and video thumbnail transitions now align with the rest of Arcile.

---

# v1.5.0

**Release Date:** July 13, 2026

**Previous public release:** v1.2.0

**Unreleased development range included:** v1.2.1 through v1.5.0

**Skipped public versions:** v1.3.0 and v1.4.0

Arcile v1.5.0 consolidates the unreleased v1.2.x, v1.3.x, and v1.4.x development series into the first public release since v1.2.0. It focuses on independently owned features, safer storage and file handoffs, more dependable Gallery and viewer behavior, and startup, navigation, and feedback reliability.

## What's New Since v1.2.0

### Architecture & Startup Reliability
- **Independent feature ownership:** Browser, Home, Gallery, Recents, Trash, Settings, onboarding, archives, storage tools, plugins, and shared-file imports now own their state and workflows through focused feature and core modules.
- **Focused storage capabilities:** Browsing, mutations, media, volumes, Trash, preferences, authorization, and archive destinations use narrower storage contracts so unrelated workflows no longer share mutable state.
- **Reliable startup and restoration:** Cold launches open Home predictably, Browser restoration starts only when Browser is entered, and loading or recovery failures provide dedicated retry states instead of crashing the initial screen.
- **Lifecycle-safe authorization:** System file confirmations, settings pickers, and route-owned access survive lifecycle changes, reject stale results, and recover cleanly when access is denied or unavailable.

### File Workflows, Search & Storage Safety
- **Independent operations and feedback:** Concurrent Browser operations keep separate progress and results, cancelled work cleans staged data, and in-app feedback remains on the screen where its action originated.
- **Safer destinations and imports:** Save-to-Arcile and archive workflows validate storage-owned paths, preserve readable-folder navigation, prevent writes to unavailable or read-only locations, and reject duplicate or stale import actions.
- **Search and cache reliability:** Browser, Recents, and Trash prevent older searches from replacing newer results, while thumbnail, staging, and cleaner caches expose isolated loading, clearing, and failure states.
- **Path and metadata correctness:** File names display consistently for Android and Windows-style paths, while image metadata editing is limited to supported, writable local files.

### Gallery, Viewer & File Actions
- **Complete viewer context:** Images open anchored to the selected item with the full ordered neighboring-image carousel, including images opened from Gallery, Browser, and Trash.
- **Selection-safe viewer actions:** Gallery selection remains available in the viewer and is preserved correctly when an image is deleted or an operation fails.
- **Trash-aware viewing:** Trash images open in Arcile's read-only viewer with applicable share and open-with actions, while unavailable edit or destructive actions remain hidden.
- **Reliable multi-file sharing:** Android shares the complete selected batch with the required URI grants, and safely sends nothing if every selected file cannot be prepared.

### Navigation, Quick Access & Interface Reliability
- **Predictable back behavior:** Home now allows the system back gesture to close Arcile normally, while Browser and viewer returns retain the correct route, location, selection, and scroll context.
- **Quick Access correctness:** Custom locations are normalized before saving, restricted shortcuts use persisted Android access, and each shortcut appears in one appropriate management section.
- **Consistent file presentation:** Shared grids, lists, filters, range selection, thumbnails, fast scrolling, workflow dialogs, theming, and accessibility behavior now come from bounded reusable UI components.
- **State-accurate storage tools:** Storage Cleaner, storage usage, Activity Log, Trash, archive, and cache controls keep their loading, empty, error, and action states independent.

### Plugins & Distribution
- **Optional plugin system:** Arcile retains signed plugin discovery, compatibility checks, management, and secure file handoff without embedding optional viewers in the main app.
- **Standalone model viewer:** The bundled Arcile GLB Viewer and its install-catalog entry were removed because model viewing is now distributed as a separate standalone application.

### Documentation & Verification
- **Current project guidance:** README, website, development guidance, and release documentation now describe Arcile 1.5.0, the current modular ownership model, supported workflows, and focused module verification.
- **Regression coverage:** Focused tests cover navigation, viewer datasets and deletion, sharing, imports, storage authorization, preferences, search ordering, cancellation cleanup, architecture boundaries, and startup behavior.

---

# v1.2.0

**Release Date:** June 21, 2026

**Previous public release:** v1.1.0

**Candidate range included:** v1.1.1 through v1.2.0

Arcile v1.2.0 consolidates the v1.1.x follow-up series into a public release focused on reliability, recovery, refresh behavior, Gallery and image viewer polish, Quick Access improvements, and predictable back navigation. It does not change Arcile's local-first privacy model or add background-process lifetime behavior.

## What's New Since v1.1.0

### Activity, Backup & Recovery
- **Activity Log:** Added a local Activity tool for opened folders and foreground file-operation history, with clear controls and Home/Tools navigation.
- **Manual settings backup and restore:** Added file-based preference export and restore from Settings and onboarding, including previews, restore results, theme support, and safe error handling.
- **Durable Save to Arcile imports:** Shared-file imports now run through foreground operations with staged temp files, progress notifications, cancellation cleanup, recovery checkpoints, and mutation finalization.
- **Operation recovery checkpoints:** Interrupted copy/import work has stronger checkpoint data for staged files, finalized outputs, rollback hints, and Trash IDs.

### Refresh & Storage Reliability
- **Live media refresh:** Downloads, screenshots, gallery changes, external file updates, category data, open folders, Home carousel data, and Recent Files refresh more reliably after MediaStore and storage mutation events.
- **Recent Files refresh polish:** Pull-to-refresh now covers empty, loading, search, grid, and list states and avoids stale overlapping reloads.
- **Browser listing freshness:** Browser folders read live filesystem children where needed so Gallery image cache entries no longer hide folders in places such as Pictures.
- **Folder stats and cache stability:** Folder rows keep cached size/count visible while background refreshes run, and Room cache schema handling is documented and constrained to the intended migration path.
- **Video and thumbnail reliability:** Browser video thumbnails now fall back to direct metadata extraction when MediaStore thumbnail URIs are unavailable, with broader video extension recognition.

### Gallery & Image Viewer
- **Gallery copy/paste:** Real gallery albums support direct copy/cut paste, album-card paste actions, conflict resolution, and foreground copy/move feedback.
- **Gallery refresh and performance:** Album contents update after copy/move operations, gallery snapshots avoid stale persisted data, and album shaping/cover work moved off the main thread.
- **Image viewer details:** Viewer overlays now show position, filename, date/time, and resolution; the metadata sheet includes richer file and EXIF fields.
- **Viewer state restoration:** The image viewer preserves chrome, metadata sheet, current image, rotation, and erase-dialog state across activity recreation.
- **External image opens:** Arcile can handle external `image/*` opens with the standalone viewer, while reusing full image metadata in single-image Properties cards.
- **Deep gallery thumbnail performance:** Opening an image far down a large gallery now centers the selected bottom-strip thumbnail immediately, uses stable path keys and fixed item dimensions, and animates only nearby page changes.

### Navigation, Motion & Input
- **System predictive back:** Added Android 14+ predictive back support and expressive motion across main cards, buttons, lists, split actions, toolbar navigation, Browser, Gallery, Recents, Trash, and Archive Viewer.
- **Route-order Browser handoffs:** Browser opens from Cleaner, Recent Files, Quick Access, Storage Dashboard, Archive Viewer, and similar detail screens preserve the originating screen so back gestures unwind in the same order the user navigated.
- **Storage Cleaner local back:** Back dismisses ignored-items, delete confirmation, and details UI before leaving Cleaner.
- **Storage Dashboard handoff fix:** Dashboard and usage-map Browser handoffs return to Home instead of landing on an unintended Browser route.
- **Keyboard reliability:** Search fields, dialog name inputs, filters, and other text inputs now open the keyboard on focus/tap and stay visible above the IME.

### Onboarding & Quick Access Polish
- **Onboarding overhaul:** Refined onboarding with larger touch targets, clearer permission copy, pill-shaped status chips, reduced-motion-aware animation, and a redesigned expressive setup flow.
- **Home recent thumbnails:** Home recent-file carousel thumbnails now keep stable cache keys when scrolled offscreen and back.
- **Quick Access management:** Manage Quick Access now groups shortcuts into clearer sections, supports fullscreen drag reordering for enabled shortcuts, adds haptic switch feedback, and uses check/close symbols in home-toggle switches.
- **Home Arcile shortcut:** The Home Quick Access "All" shortcut is now labeled "Arcile" and loads the actual launcher icon for the active build.
- **Storage Cleaner layout polish:** Cleaner candidate rows keep Ignore actions readable while long risk reasons truncate cleanly.

### Security & Handoffs
- **External handoff hardening:** File open/share handoffs use carried content URI identity where available, avoid raw MediaStore path lookups, and preserve shared filenames through app-owned staged providers.
- **Backup privacy:** Local cache metadata is excluded from backup and transfer paths.
- **Secure delete reporting:** Secure delete failures are surfaced instead of being reported as successful.

### Archive Reliability
- **Extraction conflict isolation:** Archive extraction conflict decisions reset per extraction so skip and keep-both directory choices cannot leak into later archive operations.
- **Archive browser restoration:** Saved archive path and entry-prefix browsing state restore after process recreation without persisting archive passwords.
---

# v1.1.0

**Release Date:** June 14, 2026

**Previous public release:** v1.0.0

**Candidate range included:** v1.0.1 through v1.1.0

Arcile v1.1.0 is the first major post-v1.0 stable release, consolidating the v1.0.x series of updates. It brings key enhancements to the Storage Cleaner, a new Room-backed cache database for improved storage performance, and a completely revamped, gesture-driven Gallery and Media Viewer experience.

## What's New Since v1.0.0

### Storage Cleaner & Verification
- **Exact Duplicate Detection**: Replaced filename-only matching with SHA-256 validation, size narrowing, and sampled-byte verification to ensure duplicate groups represent identical file contents even if names differ.
- **Custom Cleaner Rules**: Added persisted storage cleaner rules with per-section control, name/path ignore lists, large file/old download thresholds, and restore management for ignored items.
- **Vertical Duplicate Comparison**: Redesigned duplicate comparison to stack files vertically inside a scrollable column with header details, location boxes, selection footers, and a sticky "Delete selected" action button.
- **Cleaner UI & Badges**: Aligned preview thumbnails and metadata, removed redundant buttons, and made thumbnail clicks open the file while path clicks open the folder. Offset app badges slightly with background container borders.
- **Cleaner Hub & Categories**: Moved thumbnail cache controls into Storage Cleaner, and added dedicated cleanup categories for "Marker files" and "Empty folders" alongside the renamed "Duplicate files" section.

### Gallery & Immersive Media Viewer
- **Immersive Media Viewer**: Adapted a clean media viewer layout featuring a circular Back button, a date/time info pill, a bottom scrolling thumbnail strip, and a 3-dot overflow options menu. Increased touch target sizes.
- **Gesture-Driven Interaction**: Consolidated touch listeners to support zoom-responsive panning with boundary resistance, double-tap zoom targeting, and elastic drag-to-dismiss transitions with backdrop fading.
- **EXIF Metadata Display & Scrubbing**: Integrated a full-screen EXIF bottom sheet showing camera parameters, paths, and dates, with a secure metadata scrubbing action to strip location and camera attributes.
- **Pinch-to-Resize Grids**: Enabled real-time interactive multi-touch pinch-to-resize column scaling directly on Photos and Albums grids.
- **Favorites & Custom Album Covers**: Bookmarked items are automatically grouped in a virtual "Favorites" album using the latest favorited item as the cover. Allowed designating any image in an album as its cover.
- **Timeline Date Grouping**: Formatted date headers as wrapped chips and supported timeline grouping by Day, Week, Month, or None.
- **Gallery Navigation & Swipe**: Enabled horizontal swipe gestures between Photos and Albums, preserved scroll positions, and passed surrounding context so users can swipe nearby images from any source screen.

### Storage Performance & Room Cache
- **Room Cache Database**: Replaced legacy JSON cache files with a shared Room-backed database for storage metadata, folder stats, storage nodes, and category summaries.
- **Persistent Stats & Listings**: Cached filesystem directory listings and folder statistics in Room for instant folder loading, with mutation invalidation to ensure freshness.
- **Persistent Thumbnail State**: Room-backed tracking for thumbnail identity and variant states to survive app restarts.
- **Storage Usage Cache**: Cached storage usage scans with mutation invalidation to reuse the previous scan when reopening the dashboard.
- **Decimal Storage Units**: Switched all displayed file sizes to decimal units (KB/MB/GB/TB) to align with Android Settings.

### UI & Animations
- **Expressive Spring Animations**: Customized standard spring animations to use under-damped bouncy physics and integrated volumetric slide-and-scale navigation transitions with tactile haptic clicks.
- **Predictive Back Navigation**: Fully integrated progressive predictive back gestures across core screens (Browser, Gallery, Recents, Trash, Archive Viewer), dynamically scaling layouts in real-time response to back swipes.
- **Shimmering Storage Bar**: Added a dynamic shimmering used-space loading bar that populates automatically on app start and morphs smoothly when storage details resolve.

---

# v1.0.0

**Release Date:** June 7, 2026

**Previous public release:** v0.8.0 Beta

**Beta candidate range included:** v0.8.1 through v0.9.9

Arcile v1.0.0 is the first stable release and the first release outside the beta channel. Because v0.9.0 through v0.9.9 were not released as separate public builds, this stable release includes the full post-v0.8.0 beta candidate cycle plus the final stable fixes and release verification.

## What's New Since v0.8.0 Beta

### Stable Storage Behavior
- Internal storage and SD cards are treated as indexed permanent storage, while USB/OTG drives remain temporary read/write storage that is excluded from global categories and Trash.
- USB and SD insertion/ejection now updates the Home screen immediately through faster volume observation and platform storage callbacks where available.
- Category-segmented storage bars remain limited to indexed category data. USB/OTG capacity bars stay plain, and inserting USB storage no longer collapses internal storage categories into a single-color bar.

### Home, Recents & Utilities
- The Home recent-files carousel is configurable from Settings, defaults to `20` items, hides completely at `0`, and reappears when the limit is raised again.
- Home utilities now focus on implemented tools, with cleaner preference handling and fewer duplicate or placeholder entries.
- Recent Files received expressive carousel previews, better thumbnail sizing, audio album-art support, list/grid refinements, and chronological grouping improvements.

### Archives
- Archives now open directly in the Browser as read-only virtual folders with navigation, search, sorting, selection, details, and targeted extraction.
- ZIP, 7z, TAR-family archives, and supported single-stream compression formats have safer create/list/extract flows.
- Extraction gained password retries, conflict handling, rollback for failed replacements, safer path validation, bounded prescans, and deferred source deletion only after successful completion.
- Archive-entry thumbnails are bounded and decoded defensively to avoid oversized or corrupt image failures.

### Share, Open & Privacy
- "Save to Arcile" supports Android share-sheet imports for one or many files, with destination picking and keep-both handling.
- Incoming shares are preflighted for allowed schemes, item count, total bytes, filename safety, destination space, counted streaming, and partial-failure reporting.
- Open/share handoffs prefer direct `content://` grants for user files and keep FileProvider exposure restricted to controlled staging paths.
- Arcile remains local-first and does not request internet permission.

### Operations & Recovery
- Copy, move, trash, delete, archive, and extract operations use foreground operation infrastructure with progress, cancellation, and notification context.
- Interrupted work is preserved as recovery records with retry, cleanup, and dismiss actions.
- Permanent delete and shred flows now report partial destructive failures clearly, including succeeded, skipped, failed, and cleanup-required paths.
- Smart paste conflict dialogs support replace, merge, keep both, and skip, with safer folder merging and clean numbered renames.

### Architecture & Performance
- The codebase was split into core and feature Gradle modules for UI, storage, operations, navigation, runtime, testing, browser, trash, archives, recent files, quick access, onboarding, storage cleaner, and storage usage.
- Storage APIs now use stronger domain contracts for volumes, scopes, files, listing pages, storage nodes, mutation notifications, and preferences.
- Large directories, folder stats, storage usage scans, thumbnails, archive scans, and browser listings are bounded or paged to reduce stalls.
- UI row models, immutable state, and thumbnail policies were centralized to reduce recomposition and repeated work.

### UI, Accessibility & Theming
- Material 3 Expressive theming was stabilized with dynamic colors, custom HEX palettes, Tokyo Night and Dracula presets, expressive shapes, and spring-based transitions.
- TalkBack semantics, touch targets, haptics, reduced-motion behavior, double-line filenames, marquee filenames, loading shimmer states, and snackbar behavior were polished.
- Storage Cleaner, Storage Usage Map, Trash, Archive, Settings, Home, Browser, and Recent Files all received visual and interaction refinements.

### Release Verification
- Release metadata was synchronized to `versionName` `1.0.0` and `versionCode` `100`.
- Stable APK output is named `Arcile-1.0.0.apk`.
- The release was verified with project checks, release lint, and release assembly.

---

## Beta Recap: v0.2.0 - v0.8.0

The stable release builds on the public beta milestones below. Full beta release notes remain archived in [RELEASES-BETA.md](https://github.com/qtremors/arcile/blob/9af343e9e619d06cd14e41b0dc9bd571697e26c7/beta/RELEASES-BETA.md).

### v0.2.0 Beta - Material 3 Redesign
- Introduced a major Material 3 refresh, faster MediaStore-backed search/categories, thumbnail support, settings improvements, DataStore preferences, and high-refresh-rate scrolling.

### v0.3.0 Beta - Trash, Copy/Paste & Search
- Added Trash Bin, copy/cut/paste, scoped search filters, Storage Dashboard entry points, Recent Files "See All", smart selection, and broader Material 3 Expressive polish.

### v0.4.0 Beta - External Storage & Smart Paste
- Added SD card and USB/OTG classification, per-volume storage behavior, per-volume Trash for permanent storage, smart paste conflict resolution, persistent sorting, pull-to-refresh, expanded themes, and better state restoration.

### v0.4.5 Beta - Stability & Visual Polish
- Improved category loading speed, dynamic colors, grid rendering, startup theme loading, dashboard reuse, permission UI, localization groundwork, and repository failure handling.

### v0.5.0 Beta - Security & Platform Hardening
- Raised the baseline to Android 11, hardened Trash metadata and FileProvider exposure, blocked sensitive internal files from open/share flows, improved signing/R8 readiness, and expanded accessibility/localization extraction.

### v0.6.0 Beta - Properties, Quick Access & Operations
- Added richer metadata/properties, Quick Access improvements, operation feedback, folder stats, UI controls, archive foundations, and broader operation reliability work.

### v0.7.0 Beta - Onboarding, Archives & Reliability
- Added onboarding, ZIP/7z archive workflows, Recent Files improvements, safer destructive operations, foreground progress, better thumbnails, navigation fixes, and stronger test coverage.

### v0.8.0 Beta - Storage Tools, Trash Rebuild & Safety
- Delivered rebuilt Trash metadata/recovery, Storage Cleaner, radial Storage Usage Map, advanced search filters, accessibility/haptics, safer file operations, archive safety policies, thumbnail policies, backup privacy, and comprehensive regression coverage.

Detailed beta release notes are archived in [RELEASES-BETA.md](https://github.com/qtremors/arcile/blob/9af343e9e619d06cd14e41b0dc9bd571697e26c7/beta/RELEASES-BETA.md).
