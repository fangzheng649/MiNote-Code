I will implement the requested menu updates and UI changes.

**Plan:**

1. **Update Strings (`res/values/strings.xml`):**

   * Change `notelist_menu_new` from "创建笔记" to "新建便签".

2. **Update Styles (`res/values/styles.xml`):**

   * Modify `RoundedPopupMenu` style to add `android:dropDownHeight="250dp"`. This attempts to limit the popup menu height to approximately 4.5 items (assuming \~50dp per item).

3. **Update Main Menu (`res/menu/note_list.xml`):**

   * Reorder and add items: New Note, Create Folder, Trash, Floating Window, Sync, Settings, Export Text.

   * Assign icons to all items (using local drawables where available, system drawables otherwise).

   * Ensure all items are `visible="true"`.

4. **Update Edit Menu (`res/menu/note_edit.xml`):**

   * Reorder and add items: New Note, Delete, Pin/Unpin, Move, Insert Image, Font Size, List Mode.

   * Assign icons to all items.

   * Ensure all items are `visible="true"`.

5. **Update** **`NotesListActivity.java`:**

   * Review `onPrepareOptionsMenu` and `showPopupMenu` to ensure all items are displayed correctly.

   * (Most logic for Sync, Settings, Export already exists in `onOptionsItemSelected`, just need to ensure they are enabled).

6. **Update** **`NoteEditActivity.java`:**

   * Implement the logic for "Move" (`menu_move`):

     * Add a method `showFolderSelectionDialog()` to query folders and let the user select one.

     * Update `mWorkingNote`'s folder ID upon selection and save.

   * Handle `menu_move` in `onOptionsItemSelected`.

   * Ensure "Pin/Unpin" toggles correctly.

