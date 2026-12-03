/*
 * *
 *  * Created by Vladimir Belov on 03.12.2026, 13:13
 *  * Copyright (c) 2018 - 2026. All rights reserved.
 *  * Last modified 03.12.2026, 12:23
 *
 */

package org.vovka.birthdaycountdown.utils;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.StateListDrawable;
import android.view.View;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;

import org.vovka.birthdaycountdown.R;

public class UiTools {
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
}
