package ua.contactgate;

import android.Manifest;
import android.app.Activity;
import android.app.role.RoleManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {
    private static final int REQ_CONTACTS = 10;
    private static final int REQ_ROLE = 11;
    private TextView status;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        render();
        ensurePermissionsAndRole();
    }

    private void render() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(24), dp(36), dp(24), dp(24));
        root.setGravity(Gravity.CENTER_HORIZONTAL);

        TextView title = new TextView(this);
        title.setText("Фільтр вхідних дзвінків");
        title.setTextSize(24);
        title.setTextColor(0xFF111111);
        root.addView(title, matchWrap());

        status = new TextView(this);
        status.setTextSize(16);
        status.setTextColor(0xFF444444);
        status.setPadding(0, dp(24), 0, dp(24));
        root.addView(status, matchWrap());

        Button contacts = new Button(this);
        contacts.setText("Тільки контакти");
        contacts.setAllCaps(false);
        contacts.setOnClickListener(v -> {
            if (checkSelfPermission(Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{Manifest.permission.READ_CONTACTS}, REQ_CONTACTS);
                return;
            }
            getSharedPreferences(ContactScreeningService.PREFS, MODE_PRIVATE).edit().putBoolean(ContactScreeningService.KEY_ENABLED, true).apply();
            updateStatus();
        });
        root.addView(contacts, matchWrap());

        Button all = new Button(this);
        all.setText("Усі дзвінки");
        all.setAllCaps(false);
        all.setOnClickListener(v -> {
            getSharedPreferences(ContactScreeningService.PREFS, MODE_PRIVATE).edit().putBoolean(ContactScreeningService.KEY_ENABLED, false).apply();
            updateStatus();
        });
        root.addView(all, matchWrap());

        TextView note = new TextView(this);
        note.setText("Для роботи потрібно надати доступ до контактів і призначити програму службою фільтрації викликів Android.");
        note.setTextSize(14);
        note.setTextColor(0xFF666666);
        note.setPadding(0, dp(24), 0, 0);
        root.addView(note, matchWrap());
        setContentView(root);
        updateStatus();
    }

    private void ensurePermissionsAndRole() {
        if (Build.VERSION.SDK_INT >= 23 && checkSelfPermission(Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.READ_CONTACTS}, REQ_CONTACTS);
        } else requestScreeningRole();
    }

    private void requestScreeningRole() {
        if (Build.VERSION.SDK_INT >= 29) {
            RoleManager rm = (RoleManager) getSystemService(Context.ROLE_SERVICE);
            if (rm != null && rm.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING) && !rm.isRoleHeld(RoleManager.ROLE_CALL_SCREENING)) {
                startActivityForResult(rm.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING), REQ_ROLE);
            }
        }
    }

    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(requestCode, permissions, results);
        if (requestCode == REQ_CONTACTS && results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED) requestScreeningRole();
        updateStatus();
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        updateStatus();
    }

    private void updateStatus() {
        if (status == null) return;
        boolean enabled = getSharedPreferences(ContactScreeningService.PREFS, MODE_PRIVATE).getBoolean(ContactScreeningService.KEY_ENABLED, false);
        boolean contacts = checkSelfPermission(Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED;
        boolean role = Build.VERSION.SDK_INT >= 29 && ((RoleManager)getSystemService(Context.ROLE_SERVICE)).isRoleHeld(RoleManager.ROLE_CALL_SCREENING);
        String mode = enabled ? "Режим: ТІЛЬКИ КОНТАКТИ" : "Режим: УСІ ДЗВІНКИ";
        status.setText(mode + "\n\nДоступ до контактів: " + (contacts ? "надано" : "не надано") + "\nСлужба фільтрації: " + (role ? "активна" : "не призначена"));
    }

    private int dp(int x) { return (int)(x * getResources().getDisplayMetrics().density + 0.5f); }
    private LinearLayout.LayoutParams matchWrap() { return new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT); }
}
