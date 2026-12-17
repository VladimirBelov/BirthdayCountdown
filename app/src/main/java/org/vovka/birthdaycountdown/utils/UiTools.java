/*
 * *
 *  * Created by Vladimir Belov on 17.12.2026, 18:19
 *  * Copyright (c) 2018 - 2026. All rights reserved.
 *  * Last modified 17.12.2026, 17:12
 *
 */

package org.vovka.birthdaycountdown.utils;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.Typeface;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.StateListDrawable;
import android.text.SpannableString;
import android.text.TextUtils;
import android.text.style.StyleSpan;
import android.util.Log;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.ArrayAdapter;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StyleRes;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.view.ContextThemeWrapper;
import androidx.core.widget.TextViewCompat;

import org.vovka.birthdaycountdown.Constants;
import org.vovka.birthdaycountdown.ContactsEvents;
import org.vovka.birthdaycountdown.R;
import org.vovka.birthdaycountdown.ToastExpander;

import java.util.ArrayList;
import java.util.List;

public class UiTools {
    private static final String TAG = "UiTools";
    private static final int TAG_ORIGINAL_DRAWABLE = R.id.tag_original_drawable;

    /** Добавить эффект нажатия как у кнопки для TextView */
    public static void addClickEffect(@NonNull View view) {

        // Получаем оригинальный drawable из Tag или из текущего фона
        Drawable originalDrawable;
        if (view.getTag(TAG_ORIGINAL_DRAWABLE) instanceof Drawable) {
            originalDrawable = (Drawable) view.getTag(TAG_ORIGINAL_DRAWABLE);
        } else {
            originalDrawable = view.getBackground();
            // Сохраняем оригинал в Tag для будущих вызовов
            if (originalDrawable != null && originalDrawable.getConstantState() != null) {
                view.setTag(TAG_ORIGINAL_DRAWABLE, originalDrawable);
            }
        }

        if (originalDrawable == null || originalDrawable.getConstantState() == null) {
            return; // не можем создать эффект
        }

        // Создаём pressed-состояние из ОРИГИНАЛА (не из обёртки!)
        Drawable drawablePressed = originalDrawable.getConstantState().newDrawable();
        drawablePressed.mutate();
        //drawablePressed.setColorFilter(Color.argb(50, 0, 0, 0), PorterDuff.Mode.SRC_ATOP);
        drawablePressed.setColorFilter(Color.argb(100, 128, 128, 128), PorterDuff.Mode.MULTIPLY);

        // Создаём новый StateListDrawable
        StateListDrawable listDrawable = new StateListDrawable();
        listDrawable.addState(new int[]{android.R.attr.state_pressed}, drawablePressed);
        listDrawable.addState(new int[]{}, originalDrawable);

        // Применяем
        view.setBackground(listDrawable);
    }

    /** Добавляет возможность по долгому нажатию скопировать содержимое TextView (текст) в буфер обмена
     * @param tv TextView
     */
    public static void addCopyTextToClipboardAction(@NonNull TextView tv) {
        tv.setOnLongClickListener(v -> {
            String text = tv.getText().toString();
            if (text.isEmpty()) return true;

            Context context = v.getContext();
            ClipboardManager clipboard = (ClipboardManager) context
                    .getSystemService(Context.CLIPBOARD_SERVICE);
            ClipData clip = ClipData.newPlainText(text, text);

            if (clipboard != null) {
                clipboard.setPrimaryClip(clip);
                Toast.makeText(context, context.getString(R.string.msg_copied_to_clipboard), Toast.LENGTH_SHORT).show();
            }

            return true; // событие обработано, обычный клик не сработает
        });
    }

    /**
     * Метод для связывания кнопок "+" и "-" с ползунком SeekBar.
     *
     * @param activity активность
     * @param seek     объект SeekBar, которым нужно управлять
     * @param minusId  R.id кнопки уменьшения
     * @param plusId   R.id кнопки увеличения
     */
    public static void setupSeekBarButtons(@NonNull android.app.Activity activity, @NonNull final SeekBar seek, int minusId, int plusId) {
        View btnMinus = activity.findViewById(minusId);
        if (btnMinus != null) {
            btnMinus.setOnClickListener(v -> {
                if (!seek.isEnabled()) return;
                int progress = seek.getProgress();
                if (progress > 0) {
                    seek.setProgress(progress - 1);
                }
            });
        }

        View btnPlus = activity.findViewById(plusId);
        if (btnPlus != null) {
            btnPlus.setOnClickListener(v -> {
                if (!seek.isEnabled()) return;
                int progress = seek.getProgress();
                if (progress < seek.getMax()) {
                    seek.setProgress(progress + 1);
                }
            });
        }
    }

    /**
     * Метод для связывания кнопок "+" и "-" с ползунком SeekBar.
     *
     * @param view     view, который указан у AlertDialog как CustomTitle
     * @param seek     объект SeekBar, которым нужно управлять
     * @param minusId  R.id кнопки уменьшения
     * @param plusId   R.id кнопки увеличения
     */
    public static void setupSeekBarButtons(@NonNull View view, @NonNull final SeekBar seek, int minusId, int plusId) {
        View btnMinus = view.findViewById(minusId);
        if (btnMinus != null) {
            btnMinus.setOnClickListener(v -> {
                if (!seek.isEnabled()) return;
                int progress = seek.getProgress();
                if (progress > 0) {
                    seek.setProgress(progress - 1);
                }
            });
        }

        View btnPlus = view.findViewById(plusId);
        if (btnPlus != null) {
            btnPlus.setOnClickListener(v -> {
                if (!seek.isEnabled()) return;
                int progress = seek.getProgress();
                if (progress < seek.getMax()) {
                    seek.setProgress(progress + 1);
                }
            });
        }
    }

    /**
     * Показывает диалог со списком названий годовщин свадьбы (от 1 до 100 лет),
     * выделяя жирным шрифтом и прокручивая список к переданному возрасту.
     *
     * @param context контекст отображения диалога
     * @param age     строковое представление возраста для подсветки (может быть {@code null})
     * @param themeDialog Тема диалога из настроек
     */
    public static void showAnniversaryList(Context context, String age, @StyleRes int themeDialog) {

        int selectedAge = -1;
        int selectedPosition = -1;

        try {

            class HolidayAdapter extends ArrayAdapter<String> {

                final int selectedPosition;

                public HolidayAdapter(Context context, int resource, String[] objects, int selectedPosition) {
                    super(context, resource, objects);
                    this.selectedPosition = selectedPosition;
                }

                @NonNull
                @Override
                public View getView(int position, View convertView, @NonNull ViewGroup parent) {
                    View view = super.getView(position, convertView, parent);
                    TextView textView = view.findViewById(android.R.id.text1);

                    String item = getItem(position);
                    if (position == this.selectedPosition) {
                        SpannableString spannableString = new SpannableString(item);
                        spannableString.setSpan(new StyleSpan(Typeface.BOLD), 0, spannableString.length(), 0);
                        textView.setText(spannableString);
                    } else {
                        textView.setText(item);
                    }

                    return view;
                }
            }

            List<String> items = new ArrayList<>();
            if (age != null) {
                try {
                    selectedAge = Integer.parseInt(age);
                } catch (NumberFormatException ignored) { /**/ }
            }

            for (int i = 1; i <= 100; i++) {
                @Nullable String anCaption = StringUtils.getWeddingName(i, context, context.getResources());
                if (StringUtils.hasContent(anCaption)) {
                    String holiday = i + ": " + anCaption;
                    if (i == selectedAge) {
                        selectedPosition = items.size();
                    }
                    items.add(holiday);
                } else if (selectedAge > -1 && i == selectedAge) {
                    selectedPosition = items.size();
                    String holiday = i + ": " + " ???";
                    items.add(holiday);
                }
            }
            if (age != null && selectedPosition == -1) {
                selectedPosition = items.size();
                String holiday = age + ": " + " ???";
                items.add(holiday);
            }

            HolidayAdapter adapter = new HolidayAdapter(context, R.layout.dialog_list_item, items.toArray(new String[0]), selectedPosition);
            AlertDialog.Builder builder = new AlertDialog.Builder(new ContextThemeWrapper(context, themeDialog))
                    .setTitle(R.string.pref_CustomEvents_Anniversary_List_summary)
                    .setIcon(R.drawable.ic_event_wedding)
                    .setAdapter(adapter, null)
                    .setPositiveButton(R.string.button_ok, (dialog, which) -> dialog.cancel())
                    .setCancelable(true);
            AlertDialog alertToShow = builder.create();

            int finalSelectedPosition = selectedPosition;
            alertToShow.setOnShowListener(arg0 -> {
                try (TypedArray ta = context.getTheme().obtainStyledAttributes(R.styleable.Theme)) {
                    alertToShow.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(ta.getColor(R.styleable.Theme_dialogButtonColor, 0));
                }
                if (finalSelectedPosition > -1) {
                    alertToShow.getListView().smoothScrollToPosition(finalSelectedPosition + 4);
                }
            });

            alertToShow.requestWindowFeature(Window.FEATURE_NO_TITLE);
            alertToShow.show();

        } catch (Exception e) {
            Log.e(TAG, e.getMessage(), e);
            ToastExpander.showDebugMsg(context, StringUtils.getMethodName(3) + ": " + e);
        }
    }

    /** Показывает диалог с информацией о событии
     * @param contactsEvents Синглтон
     * @param singleEventArray Массив данных о событии
     */
    public static void showEventDetails(ContactsEvents contactsEvents, @NonNull String[] singleEventArray, Activity activity) {
        try (TypedArray ta = activity.getTheme().obtainStyledAttributes(R.styleable.Theme)) {

            final String eventInfo = StringUtils.getEventDataAsString(singleEventArray, contactsEvents.getResources());
            final String eventAsString = TextUtils.join(Constants.STRING_EOT, singleEventArray);
            final String eventSubType = singleEventArray[ContactsEvents.Position_eventSubType];
            int roundingFactor;
            if (eventSubType.equals(Constants.EventType_Calendar) || eventSubType.equals(Constants.EventType_File)) {
                roundingFactor = 1;
            } else {
                roundingFactor = contactsEvents.preferences_list_photostyle;
            }

            TextView customTitle = new TextView(activity);
            customTitle.setText(StringUtils.getFullName(singleEventArray, contactsEvents.preferences_name_format));
            customTitle.setTextIsSelectable(true);
            customTitle.setSingleLine(false);
            customTitle.setEllipsize(null);
            customTitle.setMaxLines(2);

            TypedValue tv = new TypedValue();
            activity.getTheme().resolveAttribute(android.R.attr.textAppearanceLarge, tv, true);
            TextViewCompat.setTextAppearance(customTitle, tv.resourceId);

            int iconSizePx = (int) (48 * contactsEvents.getResources().getDisplayMetrics().density);
            Drawable icon = new BitmapDrawable(contactsEvents.getResources(), contactsEvents.getEventPhoto(eventAsString, true, false, false, roundingFactor));
            icon.setBounds(0, 0, iconSizePx, iconSizePx);
            customTitle.setCompoundDrawablesRelative(icon, null, null, null);
            customTitle.setCompoundDrawablePadding((int) (16 * contactsEvents.getResources().getDisplayMetrics().density));

            int paddingPx = (int) (24 * contactsEvents.getResources().getDisplayMetrics().density);
            customTitle.setPadding(paddingPx, paddingPx, paddingPx, 0);

            AlertDialog.Builder builder = new AlertDialog.Builder(activity)
                    .setCustomTitle(customTitle)
                    .setMessage(eventInfo)
                    .setPositiveButton(R.string.button_ok, (dialog, which) -> dialog.dismiss());
            AlertDialog alertToShow = builder.create();
            int buttonColor = ta.getColor(R.styleable.Theme_dialogTextColor, 0);

            //Этот блок для того, чтобы границы выделения текста были с прозрачным фоном
            Window window = alertToShow.getWindow();
            Context themeContext = new ContextThemeWrapper(activity, contactsEvents.preferences_theme.getThemeDialog());
            int textColor = ImageUtils.resolveThemeColor(themeContext, android.R.attr.textColor);
            if (window != null) {
                int dialogBgColor = ImageUtils.resolveThemeColor(themeContext, android.R.attr.background);
                if (dialogBgColor != 0) {
                    window.setBackgroundDrawable(new ColorDrawable(dialogBgColor));
                }
            }

            alertToShow.setOnShowListener(arg0 -> {
                customTitle.setTextColor(textColor);
                TextView messageView = alertToShow.findViewById(android.R.id.message);
                if (messageView != null) {
                    messageView.setTextColor(textColor);
                    messageView.setTextIsSelectable(true);
                }
                alertToShow.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(buttonColor);
            });
            alertToShow.requestWindowFeature(Window.FEATURE_NO_TITLE);
            alertToShow.show();

        } catch (Exception e) {
            Log.e(TAG, e.getMessage(), e);
            ToastExpander.showDebugMsg(activity, StringUtils.getMethodName(3) + ": " + e);
        }
    }
}
