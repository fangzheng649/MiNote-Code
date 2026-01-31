I have completed the requested changes and verified the implementation.

**1. Menu Reorganization**
- **Main Interface (NotesListActivity):**
  - Updated the top-right menu to include: **Create Note**, **Trash**, and **Floating Window**.
  - All items now have icons as requested.
- **Edit Interface (NoteEditActivity):**
  - Updated the top-right menu to include: **New Note**, **Delete**, **Pin/Unpin**, and **Insert Image**.
  - All items have corresponding icons.

**2. UI Enhancements**
- **Rounded Menu Background:** Created a custom `RoundedPopupMenuTheme` using a new drawable `menu_popup_bg.xml` (white background with 16dp rounded corners).
- **Icons in Menus:** Implemented a reflection-based solution (`setForceShowIcon`) to force the display of icons in the standard Android PopupMenu.
- **Top Bar Layout:** Verified the main interface layout order: **Search Button** -> **Add Note (+)** -> **Menu Button** (from left to right).

**3. Functionality Fixes**
- **Search Button:** Fixed the issue where the main interface search button was unresponsive. It now correctly triggers `mSearchBar.show()`.
- **Compilation:** The project compiles successfully with all resource and code changes.

The application is now ready for testing.