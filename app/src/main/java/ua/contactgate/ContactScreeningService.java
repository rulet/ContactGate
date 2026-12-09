package ua.contactgate;

import android.database.Cursor;
import android.net.Uri;
import android.provider.ContactsContract;
import android.telecom.Call;
import android.telecom.CallScreeningService;
import android.telecom.Connection;
import android.telephony.PhoneNumberUtils;

public class ContactScreeningService extends CallScreeningService {
    public static final String PREFS = "filter_settings";
    public static final String KEY_ENABLED = "contacts_only";

    @Override public void onScreenCall(Call.Details details) {
        if (details.getCallDirection() != Call.Details.DIRECTION_INCOMING) return;
        boolean enabled = getSharedPreferences(PREFS, MODE_PRIVATE).getBoolean(KEY_ENABLED, false);
        if (!enabled) {
            respondToCall(details, new CallResponse.Builder().setDisallowCall(false).setRejectCall(false).setSilenceCall(false).setSkipCallLog(false).setSkipNotification(false).build());
            return;
        }
        Uri handle = details.getHandle();
        String number = handle == null ? null : handle.getSchemeSpecificPart();
        boolean known = number != null && isInContacts(number);
        CallResponse response = new CallResponse.Builder()
                .setDisallowCall(!known)
                .setRejectCall(!known)
                .setSilenceCall(false)
                .setSkipCallLog(false)
                .setSkipNotification(false)
                .build();
        respondToCall(details, response);
    }

    private boolean isInContacts(String number) {
        Cursor c = null;
        try {
            c = getContentResolver().query(
                    ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                    new String[]{ContactsContract.CommonDataKinds.Phone.NUMBER},
                    null, null, null);
            if (c == null) return false;
            while (c.moveToNext()) {
                String saved = c.getString(0);
                if (saved != null && PhoneNumberUtils.compare(number, saved)) return true;
            }
        } catch (SecurityException ignored) {
        } finally {
            if (c != null) c.close();
        }
        return false;
    }
}
