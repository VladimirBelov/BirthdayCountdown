/*
 * *
 *  * Created by Vladimir Belov on 25.12.2026, 23:41
 *  * Copyright (c) 2018 - 2026. All rights reserved.
 *  * Last modified 25.12.2026, 23:26
 *
 */
package org.vovka.birthdaycountdown;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.res.Resources;
import android.content.res.TypedArray;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.AttributeSet;
import android.util.Log;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.ColorInt;
import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.view.ContextThemeWrapper;

import org.vovka.birthdaycountdown.utils.ImageUtils;
import org.vovka.birthdaycountdown.utils.StringUtils;
import org.vovka.birthdaycountdown.utils.UiTools;

import java.util.ArrayList;
import java.util.List;
/**
 ColorPicker - это пользовательский элемент управления, который позволяет пользователю выбрать цвет из предопределенного набора вариантов
 или выбрать цвет с помощью RGB-слайдеров. Его можно использовать в макетах или программно.
 Этот класс предоставляет визуальный интерфейс выбора цвета в приложении Android. Он предлагает
 несколько способов выбора цвета, включая сетку предопределенных вариантов цветов и RGB-селектор.
 Основные характеристики:
 Предопределенные варианты цветов: Представляет сетку цветов для удобного выбора.
 RGB-селектор: Позволяет пользователям точно настроить выбор цвета с помощью слайдеров Красный, Зеленый, Синий и Альфа.
 HSV-спектр: Визуальный выбор цвета через цветовой круг с маркером текущей позиции.
 Настраиваемый: Может быть настроен через атрибуты XML или программно.
 */
class ColorPicker extends FrameLayout implements View.OnClickListener {
    private static final String TAG = "ColorPicker";
    private int[] mColorChoices = {};
    private int mValue = 0;
    private int mDefaultValue = 0;
    private boolean mEnableCustomColors = true;
    private int mItemLayoutId = R.layout.item_color;
    private int mNumColumns = 5;
    private String mSelectDialogTitle = "";
    private int mSelectDialogIcon;
    private ColorGridAdapter mAdapter;
    private final Context context;
    private final ContactsEvents eventsData = ContactsEvents.getInstance();
    private final Resources res = eventsData.getResources();

    // Интерфейс обратного вызова для передачи результата
    public interface OnColorSelectedListener {
        void onColorSelected(String id, int color);
    }

    public ColorPicker(@NonNull Context context) {
        super(context);
        this.context = context;
        initAttrs(null, 0);
    }

    public ColorPicker(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        this.context = context;
        initAttrs(attrs, 0);
    }

    public ColorPicker(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        this.context = context;
        initAttrs(attrs, defStyleAttr);
    }

    @SuppressLint("DiscouragedApi")
    private void initAttrs(AttributeSet attrs, int defStyleAttr) {
        LayoutInflater.from(getContext()).inflate(R.layout.picker_color, this);
        setOnClickListener(this);

        TypedArray ta = getContext().getTheme().obtainStyledAttributes(attrs, R.styleable.ColorPreference, defStyleAttr, 0);

        try {
            mSelectDialogTitle = ta.getString(R.styleable.ColorPreference_dialogTitle);
            mSelectDialogIcon = ta.getResourceId(R.styleable.ColorPreference_dialogIcon, 0);
            mItemLayoutId = ta.getResourceId(R.styleable.ColorPreference_itemLayout, mItemLayoutId);
            mNumColumns = ta.getInteger(R.styleable.ColorPreference_numColumns, mNumColumns);
            mDefaultValue = ta.getColor(R.styleable.ColorPreference_defaultValue, 0);
            mValue = ta.getInteger(R.styleable.ColorPreference_defaultValue, mDefaultValue);
            int choicesResId = ta.getResourceId(R.styleable.ColorPreference_choices, R.array.default_color_choice_values);
            if (choicesResId > 0) {
                mColorChoices = ta.getResources().getIntArray(choicesResId);
            }
            mEnableCustomColors = ta.getBoolean(R.styleable.ColorPreference_enableCustomColors, mEnableCustomColors);

            if (ta.hasValue(R.styleable.ColorPreference_title)) {
                int id = getResources().getIdentifier(Constants.EXTRA_TITLE, Constants.RES_TYPE_ID, Constants.RES_PACKAGE_ANDROID);
                if (id > 0) {
                    TextView view = findViewById(id);
                    if (view != null)
                        view.setText(ta.getString(R.styleable.ColorPreference_title));
                }
            }
            if (ta.hasValue(R.styleable.ColorPreference_summary)) {
                int id = getResources().getIdentifier("summary", Constants.RES_TYPE_ID, Constants.RES_PACKAGE_ANDROID);
                if (id > 0) {
                    TextView view = findViewById(id);
                    if (view != null)
                        view.setText(ta.getString(R.styleable.ColorPreference_summary));
                }
            }

            int id = getResources().getIdentifier("icon", Constants.RES_TYPE_ID, Constants.RES_PACKAGE_ANDROID);
            if (id > 0) {
                ImageView view = findViewById(id);
                if (view != null) {
                    if (ta.hasValue(R.styleable.ColorPreference_icon)) {
                        view.setImageResource(ta.getResourceId(R.styleable.ColorPreference_icon, 0));
                        view.setVisibility(View.VISIBLE);
                    } else {
                        view.setVisibility(View.GONE);
                    }
                }
            }
            setColor(mValue);

        } catch (Exception e) {
            Log.e(TAG, e.getMessage(), e);
            ToastExpander.showDebugMsg(getContext(), StringUtils.getMethodName(3) + ": " + e);
        } finally {
            ta.recycle();
        }
    }

    public void setColor(int color) {
        mValue = color;
        @SuppressLint("DiscouragedApi") int id = getResources().getIdentifier("icon1", Constants.RES_TYPE_ID, Constants.RES_PACKAGE_ANDROID);
        if (id > 0) {
            View view = findViewById(id);
            if (view != null) {
                setColorViewValue(view, mValue);
            }
        }
    }

    public int getColor() {
        return mValue;
    }

    @Override
    public void onClick(View v) {
        try {
            // Вызов без слушателя, если кликнули просто по view (например, в настройках)
            selectColor(Integer.MIN_VALUE, Integer.MIN_VALUE, mEnableCustomColors, null, null);
        } catch (Exception e) {
            Log.e(TAG, e.getMessage(), e);
            ToastExpander.showDebugMsg(getContext(), StringUtils.getMethodName(3) + ": " + e);
        }
    }

    /**
     * Выбор цвета. Если initValue и defaultValue = Integer.MIN_VALUE, то это вызов без слушателя (например, кликнули по view в настройках виджета)
     *
     * @param initValue          Начальное значение
     * @param defaultValue       Значение по-умолчанию
     * @param enableCustomColors Включить возможность выбирать пользовательские цвета
     * @param idToPass           Id для возврата результата
     * @param listener           Интерфейс возврата результата
     */
    void selectColor(@ColorInt int initValue, @ColorInt int defaultValue, boolean enableCustomColors, String idToPass, OnColorSelectedListener listener) {
        try {

            View rootView = View.inflate(new ContextThemeWrapper(context, eventsData.preferences_theme.themeMain), R.layout.dialog_colors, null);

            mAdapter = new ColorGridAdapter();
            if (initValue != Integer.MIN_VALUE) {
                mAdapter.setSelectedColor(initValue);
            } else if (defaultValue != Integer.MIN_VALUE) {
                mAdapter.setSelectedColor(defaultValue);
            } else {
                mAdapter.setSelectedColor(mValue);
            }
            if (defaultValue != Integer.MIN_VALUE) {
                mDefaultValue = defaultValue;
            }
            mEnableCustomColors = enableCustomColors;

            AlertDialog.Builder colorDialogBuilder = new AlertDialog.Builder(new ContextThemeWrapper(getContext(), eventsData.preferences_theme.themeDialog))
                    .setTitle(mSelectDialogTitle)
                    .setIcon(mSelectDialogIcon)
                    .setView(rootView);

            if (mEnableCustomColors) {
                colorDialogBuilder.setNeutralButton(R.string.button_rgb, (dialog, which) -> {
                    dialog.dismiss();
                    selectRGBColor(initValue, defaultValue, idToPass, listener);
                });
            }
            if (mDefaultValue != 0 && mDefaultValue != mAdapter.mSelectedColor) {
                colorDialogBuilder.setPositiveButton(R.string.button_reset, (dialog, which) -> {
                    setColor(mDefaultValue);
                    returnResult(idToPass, mDefaultValue, listener);
                });
            }

            AlertDialog colorDialog = colorDialogBuilder.create();

            GridView mColorGrid = rootView.findViewById(R.id.color_grid);
            if (mColorGrid != null) {
                mColorGrid.setNumColumns(mNumColumns);
                mColorGrid.setAdapter(mAdapter);
                mColorGrid.setOnItemClickListener((listView, view, position, itemId) -> {
                    int colorInt = mAdapter.getItem(position);
                    setColor(colorInt);
                    eventsData.setRecentColor(colorInt);
                    returnResult(idToPass, colorInt, listener);
                    colorDialog.dismiss();
                });
                mColorGrid.setOnItemLongClickListener((parent, view, position, id) -> {
                    Toast.makeText(context,
                            res.getString(R.string.pref_Color_title) +
                                    " " +
                                    ImageUtils.toARGBString(mAdapter.getItem(position))
                            , Toast.LENGTH_SHORT).show();
                    return true;
                });
            }
            colorDialog.setOnCancelListener(dialog -> returnResult(null, 0, listener));
            View mCaptionView = rootView.findViewById(R.id.caption);
            if (mCaptionView != null) {
                mCaptionView.setVisibility(View.GONE);
            }

            colorDialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
            colorDialog.show();

        } catch (Exception e) {
            Log.e(TAG, e.getMessage(), e);
            ToastExpander.showDebugMsg(getContext(), StringUtils.getMethodName(3) + ": " + e);
        }
    }

    private void returnResult(String idToPass, int colorInt, OnColorSelectedListener listener) {
        if (listener != null) {
            try {
                listener.onColorSelected(idToPass, colorInt);
            } catch (Exception e) {
                Log.e(TAG, "Error in color listener", e);
            }
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    public void selectRGBColor(int initValue, int defaultValue, String idToPass, OnColorSelectedListener listener) {
        try {
            TypedArray ta = context.getTheme().obtainStyledAttributes(R.styleable.Theme);

            final AlertDialog.Builder builder = new AlertDialog.Builder(new ContextThemeWrapper(getContext(), eventsData.preferences_theme.themeDialog))
                    .setPositiveButton(R.string.button_ok, null)
                    .setNegativeButton(R.string.button_cancel, (dialog, which) -> {
                        returnResult(null, 0, listener);
                        dialog.cancel();
                    });

            if (defaultValue != Integer.MIN_VALUE) {
                builder.setNeutralButton(R.string.button_reset, null);
            }

            if (eventsData.preferences_theme.themeEditText != 0) {
                builder.getContext().setTheme(eventsData.preferences_theme.themeEditText);
            } else {
                builder.getContext().setTheme(ContactsEvents.themeEditText_default);
            }

            AlertDialog dialog = builder.create();
            View view = View.inflate(new ContextThemeWrapper(getContext(), eventsData.preferences_theme.themeMain), R.layout.dialog_rgbcolor, null);
            dialog.setView(view);

            if (mSelectDialogTitle == null || mSelectDialogTitle.isEmpty()) {
                View caption = view.findViewById(R.id.caption);
                caption.setVisibility(View.GONE);
            } else {
                TextView titleView = view.findViewById(R.id.title);
                titleView.setText(mSelectDialogTitle);
            }
            ImageView icon = view.findViewById(R.id.icon);
            if (mSelectDialogIcon != 0) {
                icon.setImageResource(mSelectDialogIcon);
            } else {
                icon.setVisibility(View.GONE);
            }

            if (initValue != Integer.MIN_VALUE) {
                mValue = initValue;
            }

            TextView color_label = view.findViewById(R.id.color_label);
            color_label.setText(res.getString(R.string.pref_Color_title));

            final int[] colorValue = {mValue};
            TextView color_edit = view.findViewById(R.id.color_edit);
            color_edit.setText(ImageUtils.toARGBString(colorValue[0]));

            ImageView color_preview = view.findViewById(R.id.color_preview);
            setColorViewValue(color_preview, colorValue[0]);

            TextView seek1_label = view.findViewById(R.id.seek1_label);
            seek1_label.setText(res.getString(R.string.pref_Red_title));
            SeekBar seekRedColor = view.findViewById(R.id.seekRedColor);
            seekRedColor.setProgress(Color.red(colorValue[0]));
            TextView seek1_progress = view.findViewById(R.id.seek1_progress);
            seek1_progress.setText(String.valueOf(seekRedColor.getProgress()));

            TextView seek2_label = view.findViewById(R.id.seek2_label);
            seek2_label.setText(res.getString(R.string.pref_Green_title));
            SeekBar seekGreenColor = view.findViewById(R.id.seekGreenColor);
            seekGreenColor.setProgress(Color.green(colorValue[0]));
            TextView seek2_progress = view.findViewById(R.id.seek2_progress);
            seek2_progress.setText(String.valueOf(Color.green(colorValue[0])));

            TextView seek3_label = view.findViewById(R.id.seek3_label);
            seek3_label.setText(res.getString(R.string.pref_Blue_title));
            SeekBar seekBlueColor = view.findViewById(R.id.seekBlueColor);
            seekBlueColor.setProgress(Color.blue(colorValue[0]));
            TextView seek3_progress = view.findViewById(R.id.seek3_progress);
            seek3_progress.setText(String.valueOf(Color.blue(colorValue[0])));

            TextView seek4_label = view.findViewById(R.id.seek4_label);
            seek4_label.setText(res.getString(R.string.pref_Alpha_title));
            SeekBar seekTransparency = view.findViewById(R.id.seekTransparency);
            seekTransparency.setProgress(255 - Color.alpha(colorValue[0]));
            TextView seek4_progress = view.findViewById(R.id.seek4_progress);
            seek4_progress.setText(String.valueOf(255 - Color.alpha(colorValue[0])));

            // === ЦВЕТОВОЙ СПЕКТР ===
            ImageView colorSpectrum = view.findViewById(R.id.color_spectrum);
            final View colorMarker = view.findViewById(R.id.color_marker);
            final int spectrumWidth = 400;
            final int spectrumHeight = 200;
            final float[] currentHsv = new float[3];
            Color.colorToHSV(colorValue[0], currentHsv);

            // Создаём полный HSV спектр
            Bitmap spectrumBitmap = createFullHSVSpectrumBitmap(spectrumWidth, spectrumHeight);
            colorSpectrum.setImageBitmap(spectrumBitmap);

            // Метод для обновления позиции маркера
            Runnable updateMarkerPosition = () -> {
                if (colorSpectrum.getWidth() > 0 && colorSpectrum.getHeight() > 0) {
                    Color.colorToHSV(colorValue[0], currentHsv);

                    float hue = currentHsv[0];        // 0-360
                    float saturation = currentHsv[1]; //  0-1
                    float value = currentHsv[2];      // 0-1

                    float x;
                    if (saturation < 1.0f) {
                        // Мы в левой 15% зоне (серая зона)
                        // saturation: 0..1.0 -> x: 0..15% ширины
                        x = saturation * (colorSpectrum.getWidth() * 0.15f);
                    } else {
                        // Мы в правой 85% зоне (цветовая зона)
                        // hue: 0-360 -> x: 15%-100% ширины
                        x = (0.15f * colorSpectrum.getWidth()) +
                                ((hue / 360.0f) * (0.85f * colorSpectrum.getWidth()));
                    }

                    float y = (1.0f - value) * colorSpectrum.getHeight();

                    float markerX = x - colorMarker.getWidth() / 2f;
                    float markerY = y - colorMarker.getHeight() / 2f;

                    markerX = Math.max(0, Math.min(markerX, colorSpectrum.getWidth() - colorMarker.getWidth()));
                    markerY = Math.max(0, Math.min(markerY, colorSpectrum.getHeight() - colorMarker.getHeight()));

                    colorMarker.setX(markerX);
                    colorMarker.setY(markerY);
                }
            };

            colorSpectrum.post(updateMarkerPosition);

            // Обработчик касаний по спектру
            colorSpectrum.setOnTouchListener((v, event) -> {
                if (event.getAction() == MotionEvent.ACTION_DOWN ||
                        event.getAction() == MotionEvent.ACTION_MOVE) {

                    float x = event.getX();
                    float y = event.getY();

                    int viewWidth = colorSpectrum.getWidth();
                    int viewHeight = colorSpectrum.getHeight();

                    if (viewWidth > 0 && viewHeight > 0) {
                        // Ограничиваем координаты границами ImageView
                        x = Math.max(0, Math.min(x, viewWidth - 1));
                        y = Math.max(0, Math.min(y, viewHeight - 1));

                        float hue;
                        float saturation;

                        // Левые 15%: градиент от белого к цвету (насыщенность растёт)
                        if (x < viewWidth * 0.15f) {
                            saturation = x / (viewWidth * 0.15f);
                            hue = 0; // Для белого/серого hue не важен
                        } else {
                            // Правые 85%: полная насыщенность, меняется hue
                            saturation = 1.0f;
                            // === hue считаем от правой 85% зоны ===
                            hue = ((x - (viewWidth * 0.15f)) / (viewWidth * 0.85f)) * 360.0f;
                        }

                        float value = 1.0f - (y / viewHeight);
                        int alpha = 255; //Color.alpha(colorValue[0]);
                        int newColor = Color.HSVToColor(alpha, new float[]{hue, saturation, value});

                        colorValue[0] = newColor;

                        seekRedColor.setProgress(Color.red(newColor));
                        seekGreenColor.setProgress(Color.green(newColor));
                        seekBlueColor.setProgress(Color.blue(newColor));

                        seek1_progress.setText(String.valueOf(Color.red(newColor)));
                        seek2_progress.setText(String.valueOf(Color.green(newColor)));
                        seek3_progress.setText(String.valueOf(Color.blue(newColor)));

                        color_edit.setText(ImageUtils.toARGBString(newColor));
                        setColorViewValue(color_preview, newColor);

                        // Обновляем позицию маркера
                        updateMarkerPosition.run();
                    }
                }
                return true;
            });
            // === КОНЕЦ ЦВЕТОВОГО СПЕКТРА ===

            color_edit.addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) { /**/ }
                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) { /**/ }
                @Override
                public void afterTextChanged(Editable s) {
                    try {
                        String colorString = color_edit.getText().toString();
                        if (!colorString.startsWith(Constants.STRING_HASH) && colorString.matches("\\d+"))
                            colorString = Constants.STRING_HASH + colorString;
                        int colorInt = Color.parseColor(colorString);
                        colorValue[0] = colorInt;
                        seekRedColor.setProgress(Color.red(colorInt));
                        seekGreenColor.setProgress(Color.green(colorInt));
                        seekBlueColor.setProgress(Color.blue(colorInt));
                        seekTransparency.setProgress(255 - Color.alpha(colorInt));
                        setColorViewValue(color_preview, colorInt);
                        colorSpectrum.post(updateMarkerPosition);
                    } catch (Exception e) { /**/ }
                }
            });

            seekRedColor.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                    seek1_progress.setText(String.valueOf(progress));
                    colorValue[0] = Color.argb(255 - seekTransparency.getProgress(), seekRedColor.getProgress(), seekGreenColor.getProgress(), seekBlueColor.getProgress());
                    setColorViewValue(color_preview, colorValue[0]);
                    colorSpectrum.post(updateMarkerPosition);
                }
                @Override
                public void onStartTrackingTouch(SeekBar seekBar) {}
                @Override
                public void onStopTrackingTouch(SeekBar seekBar) {
                    color_edit.setText(ImageUtils.toARGBString(colorValue[0]));
                }
            });
            UiTools.setupSeekBarButtons(view, seekRedColor, R.id.btnRedColorMinus, R.id.btnRedColorPlus);

            seekGreenColor.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                    seek2_progress.setText(String.valueOf(progress));
                    colorValue[0] = Color.argb(255 - seekTransparency.getProgress(), seekRedColor.getProgress(), seekGreenColor.getProgress(), seekBlueColor.getProgress());
                    setColorViewValue(color_preview, colorValue[0]);
                    colorSpectrum.post(updateMarkerPosition);
                }
                @Override
                public void onStartTrackingTouch(SeekBar seekBar) {}
                @Override
                public void onStopTrackingTouch(SeekBar seekBar) {
                    color_edit.setText(ImageUtils.toARGBString(colorValue[0]));
                }
            });
            UiTools.setupSeekBarButtons(view, seekGreenColor, R.id.btnGreenColorMinus, R.id.btnGreenColorPlus);

            seekBlueColor.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                    seek3_progress.setText(String.valueOf(progress));
                    colorValue[0] = Color.argb(255 - seekTransparency.getProgress(), seekRedColor.getProgress(), seekGreenColor.getProgress(), seekBlueColor.getProgress());
                    setColorViewValue(color_preview, colorValue[0]);
                    colorSpectrum.post(updateMarkerPosition);
                }
                @Override
                public void onStartTrackingTouch(SeekBar seekBar) {}
                @Override
                public void onStopTrackingTouch(SeekBar seekBar) {
                    color_edit.setText(ImageUtils.toARGBString(colorValue[0]));
                }
            });
            UiTools.setupSeekBarButtons(view, seekBlueColor, R.id.btnBlueColorMinus, R.id.btnBlueColorPlus);

            seekTransparency.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                    seek4_progress.setText(String.valueOf(progress));
                    colorValue[0] = Color.argb(255 - seekTransparency.getProgress(), seekRedColor.getProgress(), seekGreenColor.getProgress(), seekBlueColor.getProgress());
                    color_edit.setText(ImageUtils.toARGBString(colorValue[0]));
                    setColorViewValue(color_preview, colorValue[0]);
                }
                @Override
                public void onStartTrackingTouch(SeekBar seekBar) {}
                @Override
                public void onStopTrackingTouch(SeekBar seekBar) {}
            });
            UiTools.setupSeekBarButtons(view, seekTransparency, R.id.btnTransparencyMinus, R.id.btnTransparencyPlus);

            dialog.setOnShowListener(arg0 -> {
                final Button buttonPositive = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
                final View buttonBar = (View) buttonPositive.getParent();
                buttonBar.setBackgroundColor(ta.getColor(R.styleable.Theme_editTextBackgroundCustom, 0));

                buttonPositive.setOnClickListener(v -> {
                    try {
                        String colorString = color_edit.getText().toString();
                        if (!colorString.startsWith(Constants.STRING_HASH)) colorString = Constants.STRING_HASH + colorString;
                        int colorInt = Color.parseColor(colorString);
                        setColor(colorInt);
                        eventsData.setRecentColor(colorInt);
                        returnResult(idToPass, colorInt, listener);
                        dialog.cancel();
                    } catch (IllegalArgumentException e) {
                        ToastExpander.showInfoMsg(getContext(), res.getString(R.string.msg_color_parse_error));
                    }
                });

                if (defaultValue != Integer.MIN_VALUE) {
                    final Button buttonNeutral = dialog.getButton(AlertDialog.BUTTON_NEUTRAL);
                    buttonNeutral.setOnClickListener(v -> {
                        colorValue[0] = defaultValue;
                        color_edit.setText(ImageUtils.toARGBString(colorValue[0]));
                        seekRedColor.setProgress(Color.red(colorValue[0]));
                        seekGreenColor.setProgress(Color.green(colorValue[0]));
                        seekBlueColor.setProgress(Color.blue(colorValue[0]));
                        seekTransparency.setProgress(255 - Color.alpha(colorValue[0]));
                        setColorViewValue(color_preview, colorValue[0]);
                        colorSpectrum.post(updateMarkerPosition);
                    });
                }
            });

            dialog.setOnDismissListener(dialogM -> ta.recycle());
            dialog.show();

        } catch (final Exception e) {
            Log.e(TAG, e.getMessage(), e);
            ToastExpander.showDebugMsg(eventsData.getContext(), StringUtils.getMethodName(3) + ": " + e);
        }
    }

    /**
     * Создаёт Bitmap с полным HSV спектром:
     * - По горизонтали: слева насыщенный белый -> цвет, справа полный цвет
     * - По вертикали: Value (1.0-0.0) - сверху яркий, снизу тёмный
     * Левые 15%: градиент насыщенности от 0 до 1
     * Остальное: полная насыщенность с изменением Hue
     */
    @SuppressWarnings("SameParameterValue")
    private Bitmap createFullHSVSpectrumBitmap(int width, int height) {
        Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        int[] pixels = new int[width * height];

        float grayscaleWidth = width * 0.15f;

        for (int y = 0; y < height; y++) {
            float value = 1.0f - (float) y / height;
            for (int x = 0; x < width; x++) {
                int color;

                if (x < grayscaleWidth) {
                    // Левая часть: градиент от белого к цвету
                    float saturation = x / grayscaleWidth;
                    float hue = 0; // Для белого/серого hue не важен
                    color = Color.HSVToColor(new float[]{hue, saturation, value});
                } else {
                    // Правая часть: полная насыщенность, меняем hue
                    float hue = ((x - grayscaleWidth) / (width - grayscaleWidth)) * 360.0f;
                    color = Color.HSVToColor(new float[]{hue, 1.0f, value});
                }

                pixels[y * width + x] = color;
            }
        }

        bitmap.setPixels(pixels, 0, width, 0, 0, width, height);
        return bitmap;
    }

    private void setColorViewValue(View view, int color) {
        try {
            if (view instanceof ImageView) {
                ImageView imageView = (ImageView) view;
                Resources res = imageView.getContext().getResources();
                int radius = (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 40, res.getDisplayMetrics());

                if (Color.alpha(color) == 0) {
                    BitmapFactory.Options opts = new BitmapFactory.Options();
                    opts.inPreferredConfig = Bitmap.Config.ARGB_8888;
                    Bitmap bm = BitmapFactory.decodeResource(res, R.drawable.transparent, opts);
                    imageView.setImageBitmap(Bitmap.createScaledBitmap(bm, radius, radius, false));
                    bm.recycle();
                    imageView.setBackgroundColor(Color.TRANSPARENT);
                    imageView.setBackground(null);
                    return;
                }
                imageView.setBackgroundColor(Color.TRANSPARENT);
                imageView.setBackground(null);
                Drawable currentDrawable = imageView.getDrawable();
                GradientDrawable colorChoiceDrawable;
                if (currentDrawable instanceof GradientDrawable) {
                    colorChoiceDrawable = (GradientDrawable) currentDrawable;
                } else {
                    colorChoiceDrawable = new GradientDrawable();
                    colorChoiceDrawable.setShape(GradientDrawable.OVAL);
                }

                int darkenedColor = Color.rgb(
                        Color.red(color) * 192 / 256,
                        Color.green(color) * 192 / 256,
                        Color.blue(color) * 192 / 256);

                colorChoiceDrawable.setSize(radius, radius);
                colorChoiceDrawable.setColor(color);
                colorChoiceDrawable.setStroke((int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 1, res.getDisplayMetrics()), darkenedColor);
                imageView.setImageDrawable(colorChoiceDrawable);
                imageView.setContentDescription(Integer.toString(color));

            } else if (view instanceof TextView) {
                ((TextView) view).setTextColor(color);
            }
        } catch (Exception e) {
            Log.e(TAG, e.getMessage(), e);
            ToastExpander.showDebugMsg(getContext(), StringUtils.getMethodName(3) + ": " + e);
        }
    }

    public void setDialogTitle(String title) {
        mSelectDialogTitle = title;
    }

    @SuppressLint("DiscouragedApi")
    public void setTitle(@StringRes int titleResId) {
        setTitle(getResources().getString(titleResId));
    }

    @SuppressLint("DiscouragedApi")
    public void setTitle(String title) {
        int id = getResources().getIdentifier(Constants.EXTRA_TITLE, Constants.RES_TYPE_ID, Constants.RES_PACKAGE_ANDROID);
        if (id > 0) {
            TextView view = findViewById(id);
            if (view != null) {
                view.setText(title);
            }
        }
    }

    @SuppressLint("DiscouragedApi")
    public void setSummary(@StringRes int summaryResId) {
        setSummary(getResources().getString(summaryResId));
    }

    @SuppressLint("DiscouragedApi")
    public void setSummary(String summary) {
        int id = getResources().getIdentifier("summary", Constants.RES_TYPE_ID, Constants.RES_PACKAGE_ANDROID);
        if (id > 0) {
            TextView view = findViewById(id);
            if (view != null) {
                view.setText(summary);
            }
        }
    }

    public void setDialogIcon(@DrawableRes int iconRes) {
        mSelectDialogIcon = iconRes;
    }

    private class ColorGridAdapter extends BaseAdapter {
        private final List<Integer> mChoices = new ArrayList<>();
        private int mSelectedColor;

        private ColorGridAdapter() {
            try {
                for (int color : mColorChoices) {
                    mChoices.add(color);
                }

                if (mEnableCustomColors) {
                    if (!mChoices.contains(mValue)) {
                        mChoices.add(mValue);
                    }

                    for (int valueInt : eventsData.preferences_RecentColors) {
                        if (!mChoices.contains(valueInt)) {
                            mChoices.add(valueInt);
                        }
                    }
                }

            } catch (final Exception e) {
                Log.e(TAG, e.getMessage(), e);
                ToastExpander.showDebugMsg(getContext(), StringUtils.getMethodName(3) + ": " + e);
            }
        }

        @Override
        public int getCount() {
            return mChoices.size();
        }

        @Override
        public Integer getItem(int position) {
            return mChoices.get(position);
        }

        @Override
        public long getItemId(int position) {
            return mChoices.get(position);
        }

        @NonNull
        @Override
        public View getView(int position, View convertView, ViewGroup container) {
            View convertedView;
            if (convertView == null) {
                convertedView = LayoutInflater.from(getContext()).inflate(mItemLayoutId, container, false);
            } else {
                convertedView = convertView;
            }

            int color = getItem(position);
            setColorViewValue(convertedView.findViewById(R.id.color_view), color);
            convertedView.setBackgroundColor(color == mSelectedColor ? 0x6633b5e5 : 0);
            return convertedView;
        }

        public void setSelectedColor(int selectedColor) {
            if (!mChoices.contains(selectedColor)) {
                mChoices.add(selectedColor);
            }
            mSelectedColor = selectedColor;
            notifyDataSetChanged();
        }
    }
}