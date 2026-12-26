package local.lapinoumod;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;

/** The LapinouMod settings page. It stays reachable from the Fire TV's own app list while the mod is off. */
public class ModActivity extends Activity {
    private TextView status;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        float density = getResources().getDisplayMetrics().density;
        int side = Math.round(48 * density);
        int gap = Math.round(18 * density);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(side, side, side, side);
        page.setBackgroundColor(0xFF10151A);
        page.addView(text("LapinouMod", 34));

        final Switch power = new Switch(this);
        power.setText("Use LapinouMod on this Fire TV");
        power.setTextSize(20);
        power.setTextColor(Color.WHITE);
        power.setSwitchPadding(gap);
        power.setPadding(gap / 2, gap / 2, gap / 2, gap / 2);
        power.setChecked(Mod.isEnabled(this));
        power.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override public void onFocusChange(View v, boolean focused) {
                v.setBackgroundColor(focused ? 0xFF2B5A75 : Color.TRANSPARENT);
            }
        });
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.setMargins(0, gap, 0, gap);
        page.addView(power, params);
        status = text("", 16);
        status.setTextColor(0xFFB0B8C0);
        page.addView(status);

        Button close = new Button(this);
        close.setText("Close");
        close.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                close();
            }
        });
        LinearLayout.LayoutParams closeParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        closeParams.setMargins(0, gap * 2, 0, 0);
        page.addView(close, closeParams);
        setContentView(page);
        power.requestFocus();
        showStatus();
        power.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(CompoundButton button, boolean on) {
                Mod.setEnabled(ModActivity.this, on);
                showStatus();
                if (!on) explainOff();
            }
        });
    }

    @Override public void onBackPressed() {
        close();
    }

    private void showStatus() {
        boolean on = Mod.isEnabled(this);
        if (!on) {
            status.setText("Off. The Home button, startup and wake work as Amazon made them.");
        } else if (!Mod.isServiceOn(this)) {
            status.setText("On, but the accessibility service is off, so the Home button still opens Amazon's page.\n"
                    + "Run the LapinouMod installer again to fix this.");
        } else {
            status.setText("On. The Home button opens the clean home page, and your startup app opens when the "
                    + "Fire TV starts or wakes.");
        }
    }

    private void explainOff() {
        new AlertDialog.Builder(this)
                .setTitle("LapinouMod is off")
                .setMessage("Your Fire TV is back to normal. No restart is needed.\n\n"
                        + "To turn it on again, open LapinouMod from your apps.")
                .setPositiveButton("Go to Amazon's home page", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface dialog, int which) {
                        close();
                    }
                })
                .setNegativeButton("Stay here", null)
                .show();
    }

    private void close() {
        if (Mod.isEnabled(this)) {
            startActivity(new Intent(this, HomeActivity.class));
        } else {
            Mod.openAmazonHome(this);
        }
        finish();
    }

    private TextView text(String value, int size) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(Color.WHITE);
        return view;
    }
}