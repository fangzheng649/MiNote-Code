I will implement the colored template folders feature as follows:

1.  **Define Folder Configuration**:
    *   Modify `TemplateManager.java` to define the target folder name and color for each template type:
        *   **Diary**: "日记本" (Yellow)
        *   **Class**: "课程笔记" (Blue)
        *   **Meeting**: "会议记录" (Red)
        *   **Weekly**: "周计划" (Green)
        *   **Monthly**: "月计划" (White)

2.  **Implement Folder Creation Logic**:
    *   In `NotesListActivity.java`, implement a helper method `getOrCreateFolder(String name, int colorId)`.
    *   This method will check if a folder with the given name exists.
    *   If it exists, return its ID.
    *   If not, create a new folder in the database with the specified name and **background color**, then return the new ID.

3.  **Route Notes to Folders**:
    *   Update `createNoteWithTemplate` in `NotesListActivity.java`.
    *   Instead of using `mCurrentFolderId` (current directory), dynamically determine the target folder ID using `getOrCreateFolder` based on the selected template.

4.  **Enable Folder Coloring in UI**:
    *   Modify `NotesListItem.java` to respect the `bg_color_id` for folders.
    *   Currently, folders use a fixed background. I will update `setBackground()` to use the colored background resources (`NoteItemBgResources.getNoteBgNormalRes(bgColorId)`) for folders, consistent with how notes are colored.

This ensures that selecting a template automatically creates the note in the correct, color-coded folder.