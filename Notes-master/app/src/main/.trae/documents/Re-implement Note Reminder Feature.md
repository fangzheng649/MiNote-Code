I will re-implement the Note Reminder feature from scratch, ensuring a complete separation from the legacy code while meeting all new UI and functional requirements.

过程中的代码编写需要自主重构而不是简单恢复之前的代码，UI设计严格参考我给出的图片。

### **Phase 1: Data Model & Backend Restoration**

1. **Update** **`WorkingNote.java`**:

   * Restore the `mAlertDate` field and its getter/setter methods.

   * Re-add `NoteColumns.ALERTED_DATE` to the `NOTE_PROJECTION` array to ensure it's loaded from the database.

   * Implement `setAlertDate(long date, boolean set)` to handle saving the reminder timestamp to the `note` table.

### **Phase 2: UI - Entry Point (NoteEditActivity)**

1. **Menu Update**:

   * Add a new menu item `menu_alert` with a bell icon to `res/menu/note_edit.xml`.

   * Ensure the icon is positioned to the left of the lock icon as requested.
2. **Interaction Logic**:

   * In `NoteEditActivity`, handle the bell icon click:

     * **If no reminder is set**: Open the new `DateTimePickerDialog`.

     * **If reminder is set**: Open the `ReminderActionDialog` (Bottom Sheet) to modify or remove it.

   * Update the icon state or show a toast when a reminder is active.

### **Phase 3: UI - Time Picker (DateTimePickerDialog)**

1. **Create** **`DateTimePickerDialog`**:

   * Implement a custom `Dialog` that appears at the bottom or center.

   * Use `DatePicker` and `TimePicker` widgets in **spinner mode** (`android:datePickerMode="spinner"`, `android:timePickerMode="spinner"`) to achieve the "sliding" wheel UI requested in Image 3.

   * Include "Cancel" and "Done" buttons to confirm the selection.

### **Phase 4: UI - Management Dialog (ReminderActionDialog)**

1. **Create** **`ReminderActionDialog`**:

   * Implement a custom `Dialog` with `Gravity.BOTTOM` to mimic the bottom sheet design in Image 4.

   * Display the current set time (e.g., "Reminder set for \[Date] \[Time]").

   * Provide options: "Remove Reminder" (移除提醒), "Reset" (重新设置), "Cancel" (取消).

### **Phase 5: Alarm Logic & Notifications**

1. **Permissions**:

   * Add `SCHEDULE_EXACT_ALARM`, `USE_FULL_SCREEN_INTENT`, `VIBRATE`, and `POST_NOTIFICATIONS` to `AndroidManifest.xml`.
2. **`NoteAlarmReceiver`**:

   * Create a new BroadcastReceiver to handle the alarm trigger.

   * **Notification**: Build a high-priority notification (Heads-up) that pops up at the top of the screen (Image 1).

     * **Content**: App icon, App name, Note title.

     * **Actions**: "Close" (关闭) and "Snooze" (稍后提醒).

     * **Sound/Vibrate**: Play the system alarm sound and vibrate to ensure the user notices it ("phone alarm rings").

   * **Click Action**: Tapping the notification opens the note in `NoteEditActivity`.
3. **Scheduling**:

   * Use `AlarmManager.setExactAndAllowWhileIdle` (or `setExact`) to schedule the reminder.

   * Handle `PendingIntent` creation with `FLAG_IMMUTABLE`.

### **Phase 6: Snooze Logic (Optional but implied)**

1. **Snooze Action**:

   * If "Snooze" is clicked in the notification, reschedule the alarm for 10 minutes later (standard snooze duration).

I will verify the implementation by compiling and running the app after these changes.
