package io.github.alexajuno.usagehook;

import android.app.Activity;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Switch;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public final class ConfigScreen extends Activity {
  private final List<Integer> minutes = new ArrayList<>();
  private EditText address;
  private TextView addressNote;
  private EditText secret;
  private TextView secretNote;
  private EditText device;
  private Choices every;
  private Switch wifiOnly;

  @Override
  protected void onCreate(Bundle saved) {
    super.onCreate(saved);
    Config config = Config.of(this);
    Page page = new Page(this);
    address = field(page, 0, R.string.address, config.address, InputType.TYPE_TEXT_VARIATION_URI);
    address.setHint(R.string.address_hint);
    addressNote = page.text(6, 13, R.color.muted);
    secret = field(page, 20, R.string.secret, config.secret, InputType.TYPE_TEXT_VARIATION_PASSWORD);
    secret.setHint(R.string.secret_hint);
    secretNote = page.text(6, 13, R.color.muted);
    device = field(page, 20, R.string.device, config.device, InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);

    page.text(20, 13, R.color.muted).setText(R.string.every);
    every = page.add(6, new Choices(this, choices(config.minutes), minutes.indexOf(config.minutes)));
    wifiOnly = page.add(20, page.styled(new Switch(this), 16, R.color.text));
    wifiOnly.setText(R.string.wifi);
    wifiOnly.setChecked(config.wifiOnly);

    Button save = page.primary(28);
    save.setText(R.string.save);
    save.setOnClickListener(this::save);
    address.addTextChangedListener(new Changed(this::note));
    note();
    Page.show(secretNote, null);
  }

  private EditText field(Page page, int gap, int label, String text, int kind) {
    TextView name = page.text(gap, 13, R.color.muted);
    name.setText(label);
    EditText field = page.add(6, page.styled(new EditText(this), 16, R.color.text));
    field.setBackgroundResource(R.drawable.field);
    field.setInputType(InputType.TYPE_CLASS_TEXT | kind);
    field.setHintTextColor(getColor(R.color.muted));
    field.setText(text);
    field.setId(View.generateViewId());
    name.setLabelFor(field.getId());
    return field;
  }

  private List<String> choices(int chosen) {
    List<String> names = new ArrayList<>(Arrays.asList(getResources().getStringArray(R.array.every)));
    for (int choice : Config.MINUTES) {
      minutes.add(choice);
    }
    if (!minutes.contains(chosen)) {
      minutes.add(chosen);
      names.add(getString(R.string.minutes, chosen));
    }
    return names;
  }

  private void note() {
    boolean plain = textOf(address).toLowerCase(Locale.ROOT).startsWith("http://");
    Page.show(addressNote, plain ? getString(R.string.address_plain) : null);
  }

  private void save(View pressed) {
    Config config = Config.of(this);
    config.address = textOf(address);
    config.secret = textOf(secret);
    config.device = textOf(device);
    config.minutes = minutes.get(every.chosen());
    config.wifiOnly = wifiOnly.isChecked();
    boolean isAddress = config.address.isEmpty() || Config.isAddress(config.address);
    boolean isSecret = Config.isSecret(config.secret);
    if (isAddress) {
      note();
    } else {
      Page.show(addressNote, getString(R.string.address_wrong));
    }
    Page.show(secretNote, isSecret ? null : getString(R.string.secret_wrong));
    if (isAddress && isSecret) {
      config.save(this);
      finish();
    }
  }

  private static String textOf(EditText field) {
    return field.getText().toString().trim();
  }

  private static final class Changed implements TextWatcher {
    private final Runnable then;

    Changed(Runnable then) {
      this.then = then;
    }

    @Override
    public void beforeTextChanged(CharSequence text, int start, int count, int after) {}

    @Override
    public void onTextChanged(CharSequence text, int start, int before, int count) {}

    @Override
    public void afterTextChanged(Editable text) {
      then.run();
    }
  }
}
