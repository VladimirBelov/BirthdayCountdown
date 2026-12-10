/*
 * *
 *  * Created by Vladimir Belov on 10.12.2026, 13:46
 *  * Copyright (c) 2018 - 2026. All rights reserved.
 *  * Last modified 10.12.2026, 13:44
 *
 */

package org.vovka.birthdaycountdown;

import static android.util.TypedValue.COMPLEX_UNIT_SP;

import android.annotation.SuppressLint;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.appwidget.AppWidgetProviderInfo;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.res.Resources;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.CalendarContract;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.style.AbsoluteSizeSpan;
import android.text.style.ForegroundColorSpan;
import android.util.Log;
import android.util.SparseIntArray;
import android.view.View;
import android.widget.RemoteViews;

import androidx.annotation.ColorInt;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;

import org.intellij.lang.annotations.JdkConstants;
import org.vovka.birthdaycountdown.utils.AppDateUtils;
import org.vovka.birthdaycountdown.utils.DeviceTools;
import org.vovka.birthdaycountdown.utils.ImageUtils;
import org.vovka.birthdaycountdown.utils.StringUtils;

import java.text.DateFormatSymbols;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Виджет Календарь является поставщиком виджетов приложений, который отображает настраиваемый календарь.
 * Он позволяет пользователям просматривать календарь за один или несколько месяцев, настраивать
 * внешний вид календаря и взаимодействовать с календарем для перемещения по месяцам и
 * просмотра событий.
 */
public class WidgetCalendar extends AppWidgetProvider {

    private static final String TAG = "WidgetCalendar";
    private final ContactsEvents eventsData = ContactsEvents.getInstance();
    private Context context;
    private Resources res;
    private final HashMap<String, Integer> eventsColorsInMonth = new HashMap<>();
    private final HashMap<String, Integer> eventsColorsOutMonth = new HashMap<>();
    @ColorInt private int colorCommon;
    @ColorInt private int colorCommonOutMonth;
    @ColorInt private int colorToday;
    @ColorInt private int colorHeaderBack;
    @ColorInt private int colorMonthTitle;
    @ColorInt private int colorArrows;
    @ColorInt private int colorWeeks;
    private boolean showUpdateProgress = false;
    private boolean colorizeSaturdays;
    private boolean colorizeSundays;
    private boolean enabledFillDays;
    private boolean colorizeDays;
    private boolean enabledHeader;
    private boolean enableYear;
    private boolean enabledWeeks;
    private boolean enableGrid;
    private boolean enableColorDots;
    private boolean enableMoonPhases;
    private boolean highlightDayOfWeek;
    private boolean weekdaysFromSunday;
    private float fontMagnify_Month;
    private float fontMagnify_Weekdays;
    /** Масштабирование размера текста */
    private float fontMagnify_Days;
    private float fontMagnify_Moon = 1.0f;
    private float monthRowTextSize;
    private int today;
    private int todayYear;
    @JdkConstants.CalendarMonth int todayMonth;
    private int todayWeekday;
    private String[] weekdays;
    private final List<String> prefElements = new ArrayList<>();
    private ArrayList<String> prefOtherEvents;
    private int prefOnClickCommon = Constants.onClick_None;
    private int prefOnClickHolidays = Constants.onClick_None;
    private boolean atLeastOneDayInMonth;
    private int rowsToDraw = 4;
    private int columnsToDraw = 3;
    private SimpleDateFormat sdfWeekDay = new SimpleDateFormat(Constants.DATE_EEE, Locale.getDefault());
    private SimpleDateFormat sdfMonthYear = new SimpleDateFormat(Constants.DATE_LLLL_YYYY, Locale.getDefault());
    private SimpleDateFormat sdfMonth = new SimpleDateFormat(Constants.DATE_LLLL, Locale.getDefault());
    private SparseIntArray colorGridMap;
    @ColorInt private int colorGrid;
    @ColorInt private int colorMoon;
    private String eventColorDot;
    private static final double SYNODIC_MONTH_MS = 29.530588853 * 24 * 60 * 60 * 1000;
    private static final long KNOWN_NEW_MOON_MS = 947182440000L;
    private static final long ONE_DAY_MS = 24 * 60 * 60 * 1000L;

    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        super.onUpdate(context, appWidgetManager, appWidgetIds);

        for (int appWidgetId : appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId);
        }
    }

    @Override
    public void onDeleted (Context context, int[] widgetIds) {

        for (int widgetId : widgetIds) {
            eventsData.removeWidgetPreference(widgetId);
        }
    }

    @Override
    public void onReceive(Context context, Intent intent) {

        super.onReceive(context, intent);
        int appWidgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID);
        AppWidgetManager appWidgetManager = AppWidgetManager.getInstance(context);

        try {

            //Log.i("onReceive", "appWidgetId = " + appWidgetId);
            if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return;

            final AppWidgetProviderInfo appWidgetInfo = appWidgetManager.getAppWidgetInfo(appWidgetId);
            if (appWidgetInfo == null) return;
            String widgetType = appWidgetInfo.provider.getShortClassName().substring(1);
            List<String> widgetPref = eventsData.getWidgetPreference(appWidgetId, widgetType);
            boolean needSavePref = false;

            //Ручное смещение месяцев
            int customMonthShift = 0;
            try {
                if (widgetPref.size() > 3) customMonthShift = Integer.parseInt(widgetPref.get(3));
            } catch (Exception e) {/**/}

            String action = intent.getAction();
            //Log.i("action", "action = " + action);
            if (Constants.ACTION_PREVIOUS_MONTH.equals(action)) {

                customMonthShift--;
                needSavePref = true;
                showUpdateProgress = true;

            } else if (Constants.ACTION_NEXT_MONTH.equals(action)) {

                customMonthShift++;
                needSavePref = true;
                showUpdateProgress = true;

            } else if (Constants.ACTION_RESET_MONTH.equals(action)) {

                customMonthShift = 0;
                needSavePref = true;
                showUpdateProgress = true;

            }

            if (needSavePref) {
                widgetPref.set(3, Integer.toString(customMonthShift));
                eventsData.setWidgetPreference(appWidgetId, TextUtils.join(",", widgetPref));
            }

        } catch (Exception e) {
            Log.e(TAG, e.getMessage(), e);
            ToastExpander.showDebugMsg(context, StringUtils.getMethodName(3) + ": " + e);
        } finally {
            updateAppWidget(context, appWidgetManager, appWidgetId);
        }
    }

    @Override
    public void onAppWidgetOptionsChanged(Context context, AppWidgetManager appWidgetManager, int appWidgetId, Bundle newOptions) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions);
        updateAppWidget(context, appWidgetManager, appWidgetId);
    }

    @SuppressLint("DiscouragedApi")
    private void updateAppWidget(@NonNull Context context, @NonNull AppWidgetManager appWidgetManager, int appWidgetId) {

        long statCurrentModuleStart = System.currentTimeMillis();

        try {

            AppWidgetProviderInfo appWidgetInfo = AppWidgetManager.getInstance(context).getAppWidgetInfo(appWidgetId);
            String widgetType = Constants.WIDGET_TYPE_CALENDAR;
            if (appWidgetInfo != null) {
                widgetType = appWidgetInfo.provider.getShortClassName().substring(1);
            }

            eventsData.setToday();
            eventsData.initLanguage(context);
            this.context = eventsData.getContext();
            this.res = eventsData.getResources();
            sdfWeekDay = new SimpleDateFormat(Constants.DATE_EEE, Locale.forLanguageTag(eventsData.currentLocale));
            sdfMonthYear = new SimpleDateFormat(Constants.DATE_LLLL_YYYY, Locale.forLanguageTag(eventsData.currentLocale));
            sdfMonth = new SimpleDateFormat(Constants.DATE_LLLL, Locale.forLanguageTag(eventsData.currentLocale));

            if (eventsData.isEmptyEventList() || System.currentTimeMillis() - eventsData.statLastComputeDates > Constants.TIME_FORCE_UPDATE + eventsData.statTimeComputeDates) {
                eventsData.getEvents();
            }

            RemoteViews rv = new RemoteViews(context.getPackageName(), R.layout.widget_calendar);

            //Прогресс обновления
            int maxRows = 4;
            if (showUpdateProgress) {
                rv.setInt(R.id.calendarAll, Constants.METHOD_SET_BACKGROUND_COLOR, 0);
                for (int row = 1; row <= maxRows; row++) {
                    int id = res.getIdentifier(Constants.RES_TYPE_CALENDAR.concat(String.valueOf(row)), Constants.RES_TYPE_ID, context.getPackageName());
                    if (id != 0) rv.setViewVisibility(id, View.GONE);
                }
                rv.setViewVisibility(R.id.progressUpdate, View.VISIBLE);
                appWidgetManager.partiallyUpdateAppWidget(appWidgetId, rv);
            }

            //Настройки
            List<String> widgetPref = eventsData.getWidgetPreference(appWidgetId, widgetType);

            //Размеры элементов
            String[] prefFontMagnify;
            int prefFontMagnify_Common = 0;
            int prefFontMagnify_Month = 0;
            int prefFontMagnify_Weekdays = 0;
            int prefFontMagnify_Days = 0;
            int prefFontMagnify_Moon = 0;
            if (widgetPref.size() > 6) {
                prefFontMagnify = widgetPref.get(6).split(Constants.REGEX_PLUS, -1);
                try {
                    prefFontMagnify_Common = Integer.parseInt(prefFontMagnify[0]);
                    if (prefFontMagnify.length > 3) {
                        prefFontMagnify_Month = Integer.parseInt(prefFontMagnify[1]);
                        prefFontMagnify_Weekdays = Integer.parseInt(prefFontMagnify[2]);
                        prefFontMagnify_Days = Integer.parseInt(prefFontMagnify[3]);
                        if (prefFontMagnify.length > 4 && !prefFontMagnify[4].isEmpty()) {
                            prefFontMagnify_Moon = Integer.parseInt(prefFontMagnify[4]);
                        } else {
                            prefFontMagnify_Moon = Math.min(0, prefFontMagnify_Days);
                        }
                    } else { // Берём общее масштабирование (для луны не больше 100%)
                        prefFontMagnify_Month = prefFontMagnify_Common;
                        prefFontMagnify_Weekdays = prefFontMagnify_Common;
                        prefFontMagnify_Days = prefFontMagnify_Common;
                        prefFontMagnify_Moon = Math.min(0, prefFontMagnify_Common);
                    }
                } catch (NumberFormatException ignored) { /**/ }
            }

            float fontMagnify_Common = (float) (1 + prefFontMagnify_Common * 0.1);
            fontMagnify_Month = (float) (1 + prefFontMagnify_Month * 0.1);
            fontMagnify_Weekdays = (float) (1 + prefFontMagnify_Weekdays * 0.1);
            fontMagnify_Days = (float) (1 + prefFontMagnify_Days * 0.1);
            fontMagnify_Moon = Math.max(0.5f, Math.min(1.0f, (float) (1 + prefFontMagnify_Moon * 0.1)));

            //Количество месяцев
            String prefLayout = res.getString(R.string.widget_config_layout_default);
            try {
                if (!widgetPref.isEmpty()) prefLayout = widgetPref.get(0);
            } catch (Exception e) {/**/}

            if (prefLayout.equals(res.getString(R.string.widget_config_layout_default))) {

                Bundle widgetOptions = appWidgetManager.getAppWidgetOptions(appWidgetId);
                if (widgetOptions != null) {
                    int minWidthDp = widgetOptions.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH);
                    float minHeightDp = widgetOptions.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT) / fontMagnify_Common;
                    int minWidthPixel = ImageUtils.Dip2Px(res, minWidthDp);
                    float heightRatio = (float)res.getDisplayMetrics().heightPixels * fontMagnify_Common / minWidthPixel;

                    if (heightRatio > 4.5) {
                        columnsToDraw = 1;
                    } else if (heightRatio > 3) {
                        columnsToDraw = 2;
                    }

                    if (minHeightDp < (DeviceTools.isSamsung() ? 125 : 60)) { //s: 118, 8.1: 58, 13+12+11: 54
                        rowsToDraw = 1;
                    } else if (minHeightDp < (DeviceTools.isSamsung() ? 255 : 140)) { //s:249, 8.1: 133, 13+12+11: 125
                        rowsToDraw = 2;
                    } else if (minHeightDp < (DeviceTools.isSamsung() ? 385 : 210)) { //s:379, 8.1: 207, 13: 195, 12: 196
                        rowsToDraw = 3;
                    }
                }

            } else {

                rowsToDraw = 1;
                columnsToDraw = 1;

                Matcher matchLayout = Pattern.compile(Constants.REGEX_CALENDAR_LAYOUT).matcher(prefLayout);
                if (matchLayout.find()) {
                    final String rows = matchLayout.group(1);
                    if (rows != null) {
                        try {
                            rowsToDraw = Integer.parseInt(rows);
                            if (rowsToDraw < 1) rowsToDraw = 1;
                        } catch (NumberFormatException ignored) { /**/ }
                    }
                    final String columns = matchLayout.group(2);
                    if (columns != null) {
                        try {
                            columnsToDraw = Integer.parseInt(columns);
                            if (columnsToDraw < 1) columnsToDraw = 1;
                        } catch (NumberFormatException ignored) { /**/ }
                    }
                }
            }

            //Стартовый месяц
            int prefMonthsShift = 0;
            try {
                if (widgetPref.size() > 1) prefMonthsShift = Integer.parseInt(widgetPref.get(1));
                if (prefMonthsShift == Integer.parseInt(res.getString(R.string.widget_config_month_shift_january_id))) {
                    prefMonthsShift = - eventsData.getToday().get(Calendar.MONTH);
                }
            } catch (Exception e) {/**/}

            //Положение
            int prefStartingMonthPosition = 0;
            try {
                if (widgetPref.size() > 2) prefStartingMonthPosition = Integer.parseInt(widgetPref.get(2));
            } catch (Exception e) {/**/}
            if (prefStartingMonthPosition == 1) { //Вверху по центру
                prefMonthsShift -= columnsToDraw / 2;
            } else if (prefStartingMonthPosition == 2) { //По центру
                prefMonthsShift -= (columnsToDraw / 2) + ((rowsToDraw - 1) / 2) * columnsToDraw;
            }

            //Ручное смещение месяцев
            int customMonthShift = 0;
            try {
                if (widgetPref.size() > 3) customMonthShift = Integer.parseInt(widgetPref.get(3));
            } catch (Exception e) {/**/}
            prefMonthsShift += customMonthShift * rowsToDraw * columnsToDraw;

            //Элементы календаря
            prefElements.clear();
            try {
                if (widgetPref.size() > 4) prefElements.addAll(Arrays.asList(widgetPref.get(4).split(Constants.REGEX_PLUS, -1)));
             } catch (Exception e) {/**/}
            enabledHeader = prefElements.contains(res.getString(R.string.widget_config_elements_month));
            enabledWeeks = prefElements.contains(res.getString(R.string.widget_config_elements_weeks));
            final boolean enabledMargins = prefElements.contains(res.getString(R.string.widget_config_elements_margins));
            enableYear = prefElements.contains(res.getString(R.string.widget_config_elements_year));
            enabledFillDays = prefElements.contains(res.getString(R.string.widget_config_elements_fill_days)); //Дни до и после месяца
            highlightDayOfWeek = prefElements.contains(res.getString(R.string.widget_config_elements_highlight_weekday));
            final boolean drawBorder = prefElements.contains(res.getString(R.string.widget_config_elements_border));
            enableMoonPhases = prefElements.contains(res.getString(R.string.widget_config_elements_moon_phases));

            boolean isPre192Config = !prefElements.contains(Constants.migration192);
            if (isPre192Config) {
                colorizeDays = true;
                enableGrid = false;
                enableColorDots = false;
            } else {
                colorizeDays = prefElements.contains(res.getString(R.string.widget_config_elements_highlight_day));
                enableGrid = prefElements.contains(res.getString(R.string.widget_config_elements_grid));
                enableColorDots = prefElements.contains(res.getString(R.string.widget_config_elements_dots));
            }

            //Источники событий и цвета по умолчанию
            List<String> prefEvents = new ArrayList<>();
            try {
                if (widgetPref.size() > 5) prefEvents = Arrays.asList(widgetPref.get(5).split(Constants.REGEX_PLUS, -1));

                @ColorInt int colorSaturday_default = res.getColor(R.color.pref_Widgets_Color_Calendar_Events_Saturday_default);
                @ColorInt int colorSunday_default = res.getColor(R.color.pref_Widgets_Color_Calendar_Events_Sunday_default);
                @ColorInt int colorEvents_default = res.getColor(R.color.pref_Widgets_Color_Calendar_Events_default);

                for (String eventId: prefEvents) {

                    if (eventId.equals(res.getString(R.string.widget_config_month_events_saturday_id))) {

                        eventsColorsInMonth.put(res.getString(R.string.widget_config_month_events_saturday_id), colorSaturday_default);
                        eventsColorsOutMonth.put(res.getString(R.string.widget_config_month_events_saturday_id),
                                Color.argb(Constants.WIDGET_CALENDAR_OUT_MONTH_TINT,
                                        Color.red(colorSaturday_default), Color.green(colorSaturday_default), Color.blue(colorSaturday_default)));

                    } else if (eventId.equals(res.getString(R.string.widget_config_month_events_sunday_id))) {

                        eventsColorsInMonth.put(res.getString(R.string.widget_config_month_events_sunday_id), colorSunday_default);
                        eventsColorsOutMonth.put(res.getString(R.string.widget_config_month_events_sunday_id),
                                Color.argb(Constants.WIDGET_CALENDAR_OUT_MONTH_TINT,
                                        Color.red(colorSunday_default), Color.green(colorSunday_default), Color.blue(colorSunday_default)));

                    } else {

                        eventsColorsInMonth.put(eventId, colorEvents_default);
                        eventsColorsOutMonth.put(eventId,
                                Color.argb(Constants.WIDGET_CALENDAR_OUT_MONTH_TINT,
                                        Color.red(colorEvents_default), Color.green(colorEvents_default), Color.blue(colorEvents_default)));

                    }

                }
            } catch (Exception e) {/**/}
            colorizeSaturdays = prefEvents.contains(res.getString(R.string.widget_config_month_events_saturday_id));
            colorizeSundays = prefEvents.contains(res.getString(R.string.widget_config_month_events_sunday_id));
            prefOtherEvents = new ArrayList<>(prefEvents);
            prefOtherEvents.remove(res.getString(R.string.widget_config_month_events_saturday_id));
            prefOtherEvents.remove(res.getString(R.string.widget_config_month_events_sunday_id));

            //Реакция на нажатие
            try {
                List<String> onclickIDs = Arrays.asList(res.getStringArray(R.array.pref_widget_month_onclick_holidays_values));
                String[] prefOnClick = null;

                if (widgetPref.size() > 15) prefOnClick = widgetPref.get(15).split(Constants.REGEX_PLUS, -1);
                if (prefOnClick != null && prefOnClick.length == 2) {
                    if (onclickIDs.contains(prefOnClick[0])) {
                        prefOnClickCommon = onclickIDs.indexOf(prefOnClick[0]);  //Смещение, не значение
                    }
                    if (onclickIDs.contains(prefOnClick[1])) {
                        prefOnClickHolidays = onclickIDs.indexOf(prefOnClick[1]);
                    }
                }
            } catch (Exception e) { /**/ }

            //Цвета

            //Фон виджета
            @ColorInt int colorWidgetBackground = ContextCompat.getColor(context, R.color.pref_Widgets_Color_Calendar_Back_default);
            @ColorInt int colorWidgetBorder = ContextCompat.getColor(context, R.color.pref_Widgets_Color_WidgetBorder_default);
            colorGrid = ContextCompat.getColor(this.eventsData.getContext(), R.color.pref_Widgets_Color_Grid_default);
            colorMoon = ContextCompat.getColor(this.eventsData.getContext(), R.color.pref_Widgets_Color_Moon_default);
            eventColorDot = context.getString(R.string.widget_config_color_dots_default);
            if (widgetPref.size() > 7 && !widgetPref.get(7).isEmpty()) {
                try {
                    String[] prefColors = widgetPref.get(7).split(Constants.REGEX_PLUS, -1);
                    if (!prefColors[0].isEmpty()) colorWidgetBackground = Color.parseColor(prefColors[0]);
                    if (prefColors.length > 1 && !prefColors[1].isEmpty()) {
                        colorWidgetBorder = Color.parseColor(prefColors[1]);
                    }
                    if (prefColors.length > 2 && !prefColors[2].isEmpty()) {
                        colorGrid = Color.parseColor(prefColors[2]);
                    }
                    if (prefColors.length > 3 && !prefColors[3].isEmpty()) {
                        eventColorDot = prefColors[3];
                    }
                    if (prefColors.length > 4 && !prefColors[4].isEmpty()) {
                        colorMoon = Color.parseColor(prefColors[4]);
                    }
                } catch (final Exception e) {/* */}
            }

            //Обычные дни
            colorCommon = res.getColor(R.color.pref_Widgets_Color_Calendar_Common_default);
            if (widgetPref.size() > 8 && !widgetPref.get(8).isEmpty()) {
                try {
                    colorCommon = Color.parseColor(widgetPref.get(8));
                } catch (final Exception e) {/* */}
            }
            colorCommonOutMonth = Color.argb(Constants.WIDGET_CALENDAR_OUT_MONTH_TINT, Color.red(colorCommon), Color.green(colorCommon), Color.blue(colorCommon));

            //Сегодня
            colorToday = res.getColor(R.color.pref_Widgets_Color_Calendar_Today_default);
            if (widgetPref.size() > 13 && !widgetPref.get(13).isEmpty()) {
                try {
                    colorToday = Color.parseColor(widgetPref.get(13));
                } catch (final Exception e) {/* */}
            }

            //Заголовок
            colorMonthTitle = res.getColor(R.color.pref_Widgets_Color_Calendar_MonthTitle_default);
            if (widgetPref.size() > 9 && !widgetPref.get(9).isEmpty()) {
                try {
                    colorMonthTitle = Color.parseColor(widgetPref.get(9));
                } catch (final Exception e) {/* */}
            }

            //Фон заголовка
            colorHeaderBack = res.getColor(R.color.pref_Widgets_Color_Calendar_HeaderBack_default);
            if (widgetPref.size() > 10 && !widgetPref.get(10).isEmpty()) {
                try {
                    colorHeaderBack = Color.parseColor(widgetPref.get(10));
                } catch (final Exception e) {/* */}
            }

            //Стрелки
            colorArrows = res.getColor(R.color.pref_Widgets_Color_Calendar_Arrows_default);
            if (widgetPref.size() > 11 && !widgetPref.get(11).isEmpty()) {
                try {
                    colorArrows = Color.parseColor(widgetPref.get(11));
                } catch (final Exception e) {/* */}
            }

            //Дни недели
            colorWeeks = res.getColor(R.color.pref_Widgets_Color_Calendar_Weeks_default);
            if (widgetPref.size() > 12 && !widgetPref.get(12).isEmpty()) {
                try {
                    colorWeeks = Color.parseColor(widgetPref.get(12));
                } catch (final Exception e) {/* */}
            }

            //Пользовательские цвета событий
            List<String> prefEventsColors = new ArrayList<>();
            try {
                if (widgetPref.size() > 14) prefEventsColors = Arrays.asList(widgetPref.get(14).split(Constants.REGEX_PLUS, -1));

                for (String color: prefEventsColors) {
                    String[] colors = color.split(":", -1);
                    if (colors.length == 2) {
                        String eventId = colors[0];
                        if (prefEvents.contains(eventId)) {
                            try {

                                @ColorInt int colorValue = Integer.parseInt(colors[1]);
                                eventsColorsInMonth.put(eventId, colorValue);
                                //Если цвет календаря прозрачный - оставляем прозрачным
                                if (Color.alpha(colorValue) == 0) {
                                    eventsColorsOutMonth.put(eventId, colorValue);
                                } else {
                                    //Иначе делаем затемнение для дней вне месяца
                                    eventsColorsOutMonth.put(eventId,
                                            Color.argb(Constants.WIDGET_CALENDAR_OUT_MONTH_TINT, Color.red(colorValue),
                                                    Color.green(colorValue), Color.blue(colorValue)));
                                }

                            } catch (NumberFormatException ignored) {/**/}
                        }
                    }
                }
            } catch (Exception e) {/**/}

            Locale locale = Locale.forLanguageTag(eventsData.currentLocale);
            Calendar cal = Calendar.getInstance(locale);
            cal.setMinimalDaysInFirstWeek(1);
            DateFormatSymbols dfs = DateFormatSymbols.getInstance(locale);
            if (cal.getFirstDayOfWeek() == Calendar.SUNDAY) {
                weekdays = dfs.getShortWeekdays();
                weekdaysFromSunday = true;
            } else { //Воскресенье - в конец списка
                List<String> listWeekDays = new ArrayList<>(Arrays.asList(dfs.getShortWeekdays()));
                String daySun = listWeekDays.remove(1);
                listWeekDays.add(daySun);
                weekdays = listWeekDays.toArray(new String[0]);
                weekdaysFromSunday = false;
            }
            //Убираем точки (pt, fr)
            for (int i = 0, weekdaysLength = weekdays.length; i < weekdaysLength; i++) {
                String day = weekdays[i];
                if (day.contains(".")) {
                    weekdays[i] = day.replace(".", "");
                }
            }

            today = cal.get(Calendar.DAY_OF_YEAR);
            todayYear = cal.get(Calendar.YEAR);
            todayMonth = cal.get(Calendar.MONTH);
            todayWeekday = cal.get(Calendar.DAY_OF_WEEK);

            //Бордюр
            rv.setInt(R.id.calendarAll, Constants.METHOD_SET_BACKGROUND_RES, drawBorder ? ImageUtils.getWidgetBorder(colorWidgetBorder, context, false) : 0);

            //Фон
            rv.setInt(R.id.calendarBack, Constants.METHOD_SET_BACKGROUND_COLOR, colorWidgetBackground);

            final int sidePadding = enabledMargins ? (int) (4 * fontMagnify_Common) : 0 ;
            final int maxColumns = 4;
            for (int row = 1; row <= maxRows; row++) {
                int id = res.getIdentifier(Constants.RES_TYPE_CALENDAR.concat(String.valueOf(row)), Constants.RES_TYPE_ID, context.getPackageName());
                if (row <= rowsToDraw) {
                    if (id != 0) rv.setViewVisibility(id, View.VISIBLE);

                    for (int column = 1; column <= maxColumns; column++) {
                        String idRow = Constants.RES_TYPE_CALENDAR.concat(String.valueOf(row)).concat("x").concat(String.valueOf(column));
                        id = res.getIdentifier(idRow, Constants.RES_TYPE_ID, context.getPackageName());
                        int idDiv = res.getIdentifier(idRow.concat("div"), Constants.RES_TYPE_ID, context.getPackageName());
                        if (id != 0) {
                            rv.removeAllViews(id);
                            if (column > columnsToDraw) {
                                rv.setViewVisibility(id, View.GONE);
                                if (idDiv != 0) rv.setViewVisibility(idDiv, View.GONE);
                            } else {
                                rv.setViewVisibility(id, View.VISIBLE);
                                if (idDiv != 0) rv.setViewVisibility(idDiv, View.VISIBLE);
                                int paddingLeft = 0;
                                int paddingRight = 0;
                                if (column == 1) { //Отступ слева
                                    paddingLeft = ImageUtils.Dip2Px(res, sidePadding);
                                }
                                if (column == columnsToDraw) { //Отступ справа
                                    paddingRight = ImageUtils.Dip2Px(res, sidePadding);
                                }
                                rv.setViewPadding(id, paddingLeft, 0, paddingRight, ImageUtils.Dip2Px(res, 4));
                            }
                        }
                    }
                } else {
                    if (id != 0) rv.setViewVisibility(id, View.GONE);
                }
            }

            //Определение периода показа дней
            int monthsToDraw = rowsToDraw * columnsToDraw;

            Calendar calFirstDay = (Calendar) cal.clone();
            calFirstDay.add(Calendar.MONTH, prefMonthsShift);
            calFirstDay.set(Calendar.DAY_OF_MONTH, 1);
            calFirstDay.set(Calendar.HOUR_OF_DAY, 0);
            calFirstDay.set(Calendar.MINUTE, 0);
            calFirstDay.set(Calendar.SECOND, 0);
            calFirstDay.set(Calendar.MILLISECOND, 0);
            int monthStartDayOfWeek = calFirstDay.get(Calendar.DAY_OF_WEEK);
            Calendar calLastDay = (Calendar) calFirstDay.clone();
            calLastDay.add(Calendar.MONTH, monthsToDraw - 1);
            calLastDay.set(Calendar.DATE, calLastDay.getActualMaximum(Calendar.DATE));

            if (calFirstDay.getFirstDayOfWeek() == Calendar.SUNDAY) { //вс - в начале
                calFirstDay.add(Calendar.DAY_OF_MONTH, 1 - monthStartDayOfWeek);
            } else {
                if (monthStartDayOfWeek == 1) {
                    calFirstDay.add(Calendar.DAY_OF_MONTH, -6);
                } else {
                    calFirstDay.add(Calendar.DAY_OF_MONTH, 2 - monthStartDayOfWeek);
                }
            }

            if (calLastDay.getFirstDayOfWeek() == Calendar.SUNDAY) { //вс - в начале
                calLastDay.add(Calendar.DAY_OF_MONTH, 7 - calLastDay.get(Calendar.DAY_OF_WEEK));
            } else {
                if (calLastDay.get(Calendar.DAY_OF_WEEK) != Calendar.SUNDAY) {
                    calLastDay.add(Calendar.DAY_OF_MONTH, 8 - calLastDay.get(Calendar.DAY_OF_WEEK));
                }
            }

            if (BuildConfig.DEBUG) {
                Log.i(TAG + ".Period", Objects.requireNonNull(ContactsEvents.sdf_DDMMYYYY.get()).format(calFirstDay.getTime())
                        + " : " + Objects.requireNonNull(ContactsEvents.sdf_DDMMYYYY.get()).format(calLastDay.getTime()));
            }

            //Заполнение типов дней для избранных событий и локальных праздников
            eventsData.fillDayTypesForCalendarWidget();
            //Заполнение типов дней из календарей по периоду
            eventsData.fillDaysTypesFromCalendars(prefOtherEvents, calFirstDay, calLastDay);
            //Заполнение типов дней из справочников
            eventsData.fillDaysTypesFromHolidays(prefOtherEvents, Constants.STRING_TYPE_HOLIDAY, Constants.eventSourceHolidayPrefix, Constants.eventTitleHolidayPrefix);
            eventsData.fillDaysTypesFromHolidays(prefOtherEvents, Constants.STRING_TYPE_OTHER_HOLIDAY, Constants.eventSourceHolidayPrefix, Constants.eventTitleHolidayPrefix);
            //Заполнение типов дней из файлов
            eventsData.fillDaysTypesFromFiles(prefOtherEvents);

            monthRowTextSize = 12 * fontMagnify_Month;

            for (int row = 1; row <= rowsToDraw; row++) {
                for (int column = 1; column <= columnsToDraw; column++) {

                    if (column * row > 1) {
                        cal = Calendar.getInstance(locale);
                        cal.setMinimalDaysInFirstWeek(1);
                        cal.add(Calendar.MONTH, ((row - 1) * columnsToDraw) + column - 1);
                    }
                    cal.add(Calendar.MONTH, prefMonthsShift);
                    cal.set(Calendar.DAY_OF_MONTH, 1);
                    AppDateUtils.clearTime(cal);

                    addMonth(appWidgetId, row, column, monthsToDraw, cal, calFirstDay, calLastDay, rv);
                }
            }

            if (eventsData.preferences_debug_on) {
                rv.setTextViewText(R.id.info, res.getString(R.string.widget_msg_updated)
                        + Objects.requireNonNull(eventsData.sdf_DDMMYYYYHHMM.get()).format(Calendar.getInstance().getTime()));
                rv.setViewVisibility(R.id.info, View.VISIBLE);
            } else {
                rv.setViewVisibility(R.id.info, View.GONE);
            }

            ToastExpander.showDebugMsg(context, widgetType + ":" + appWidgetId + "\n" + widgetPref);

            rv.setViewVisibility(R.id.progressUpdate, View.GONE);
            appWidgetManager.updateAppWidget(appWidgetId, rv);

        } catch (Exception e) {
            Log.e(TAG, e.getMessage(), e);
            ToastExpander.showDebugMsg(context, StringUtils.getMethodName(3) + ": " + e);
        } finally {
            eventsData.statTimeUpdateWidgets += System.currentTimeMillis() - statCurrentModuleStart;
            eventsData.statActiveWidgets++;
        }
    }

    /** Добавляет месяц на разметку
     * @param appWidgetId id виджета
     * @param row Порядковый номер строки месяца в отображаемом календаре
     * @param column Порядковый номер колонки месяца в отображаемом календаре
     * @param monthsToDraw Количество отображаемых месяцев (если 12 - обязательно показываем год для первого месяца года)
     * @param cal Первый день отображаемого месяца
     * @param calFirstDay Первый день календаря в виджете
     * @param calLastDay Последний день календаря в виджете
     * @param rv Разметка виджета
     */
    private void addMonth(int appWidgetId, int row, int column, int monthsToDraw, Calendar cal,
                          Calendar calFirstDay, Calendar calLastDay, RemoteViews rv) {
        try {

            final int thisMonth = cal.get(Calendar.MONTH);
            final int thisYear = cal.get(Calendar.YEAR);

            //Шапка
            RemoteViews calendarRv = new RemoteViews(context.getPackageName(), R.layout.widget_calendar_month);
            calendarRv.setInt(R.id.month_bar, Constants.METHOD_SET_BACKGROUND_COLOR, colorHeaderBack);

            if (enabledHeader) {
                calendarRv.setViewVisibility(R.id.month_bar, View.VISIBLE);
                calendarRv.setTextColor(R.id.month_label, colorMonthTitle);
                calendarRv.setTextColor(R.id.prev_month_button, colorArrows);
                calendarRv.setTextColor(R.id.next_month_button, colorArrows);
                if (enableYear || (monthsToDraw == 12 && cal.get(Calendar.MONTH) == Calendar.JANUARY)) {
                    calendarRv.setTextViewText(R.id.month_label, sdfMonthYear.format(cal.getTime()).toUpperCase());
                } else {
                    calendarRv.setTextViewText(R.id.month_label, sdfMonth.format(cal.getTime()).toUpperCase());
                }
                calendarRv.setTextViewTextSize(R.id.month_label, COMPLEX_UNIT_SP, monthRowTextSize);
                if (row == rowsToDraw) {
                    calendarRv.setViewVisibility(R.id.bottom_divider, View.GONE);
                } else {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        calendarRv.setViewLayoutHeight(R.id.bottom_divider, 2 * fontMagnify_Month, COMPLEX_UNIT_SP);
                    }
                }
            } else {
                calendarRv.setViewVisibility(R.id.month_bar, View.GONE);
            }

            //Первый день недели - ПН или ВСК
            cal.set(Calendar.DAY_OF_MONTH, 1);
            int monthStartDayOfWeek = cal.get(Calendar.DAY_OF_WEEK);

            if (cal.getFirstDayOfWeek() == Calendar.SUNDAY) { //вс - в начале
                cal.add(Calendar.DAY_OF_MONTH, 1 - monthStartDayOfWeek);
            } else {
                if (monthStartDayOfWeek == 1) {
                    cal.add(Calendar.DAY_OF_MONTH, -6);
                } else {
                    cal.add(Calendar.DAY_OF_MONTH, 2 - monthStartDayOfWeek);

                }
            }

            //Дни недели
            if (enabledWeeks) {
                RemoteViews headerRowRv = new RemoteViews(context.getPackageName(), R.layout.row_weekdays);

                boolean inMonth = thisMonth == todayMonth;
                boolean inYear = thisYear == todayYear;
                int todayWeekdayFromSunday = weekdaysFromSunday ? todayWeekday : (todayWeekday == Calendar.SUNDAY ? 7 : todayWeekday - 1);

                for (int day = Calendar.SUNDAY; day <= Calendar.SATURDAY; day++) {
                    RemoteViews dayRv = new RemoteViews(context.getPackageName(), R.layout.cell_weekday);
                    int sundayPosition =  weekdaysFromSunday ? 1 : 7;
                    int saturdayPosition =  weekdaysFromSunday ? 7 : 6;
                    if (highlightDayOfWeek && inYear && inMonth && todayWeekdayFromSunday == day) {
                        //Подсветка дня недели
                        @ColorInt int color = Color.argb(Constants.WIDGET_CALENDAR_DAY_OF_WEEK_TINT, Color.red(colorToday), Color.green(colorToday), Color.blue(colorToday));
                        if (day == sundayPosition) {
                            Integer colorFromPref = eventsColorsOutMonth.get(res.getString(R.string.widget_config_month_events_sunday_id));
                            if (colorFromPref != null) {
                                color = colorFromPref;
                            }
                        } else if (day == saturdayPosition) {
                            Integer colorFromPref = eventsColorsOutMonth.get(res.getString(R.string.widget_config_month_events_saturday_id));
                            if (colorFromPref != null) {
                                color = colorFromPref;
                            }
                        }
                        dayRv.setInt(android.R.id.text1, Constants.METHOD_SET_BACKGROUND_COLOR, color);
                        if (Color.red(color) + Color.green(color) + Color.blue(color) > 180 * 3) {
                            dayRv.setTextColor(android.R.id.text1, res.getColor(R.color.black));
                        } else {
                            dayRv.setTextColor(android.R.id.text1, res.getColor(R.color.white));
                        }
                    } else {
                        @ColorInt int color = colorWeeks;
                        if (day == sundayPosition) {
                            Integer colorFromPref = eventsColorsInMonth.get(res.getString(R.string.widget_config_month_events_sunday_id));
                            if (colorFromPref != null) {
                                color = colorFromPref;
                            }
                        } else if (day == saturdayPosition) {
                            Integer colorFromPref = eventsColorsInMonth.get(res.getString(R.string.widget_config_month_events_saturday_id));
                            if (colorFromPref != null) {
                                color = colorFromPref;
                            }
                        }
                        dayRv.setTextColor(android.R.id.text1, color);
                    }
                    dayRv.setTextViewText(android.R.id.text1, weekdays[day]);
                    dayRv.setTextViewTextSize(android.R.id.text1, COMPLEX_UNIT_SP, 10 * fontMagnify_Weekdays);
                    headerRowRv.addView(R.id.row_container, dayRv);
                }
                headerRowRv.setInt(R.id.row_container, Constants.METHOD_SET_BACKGROUND_COLOR, colorHeaderBack);
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    headerRowRv.setViewLayoutMargin(R.id.row_container, RemoteViews.MARGIN_TOP, -4, COMPLEX_UNIT_SP);
                }
                calendarRv.addView(R.id.days, headerRowRv);
            }

            //Дни
            int maxWeeks = 6;
            for (int week = 0; week < maxWeeks; week++) {
                RemoteViews rowRv = new RemoteViews(context.getPackageName(), R.layout.row_week);
                atLeastOneDayInMonth = false;
                for (int day = 0; day < 7; day++) {
                    RemoteViews rvCell = composeDayCell(cal, thisMonth, appWidgetId, calFirstDay, calLastDay);
                    if (rvCell != null) rowRv.addView(R.id.row_container, rvCell);
                    cal.add(Calendar.DAY_OF_MONTH, 1);
                }
                if (week < maxWeeks - 1 || atLeastOneDayInMonth) { //Если не последняя неделя или есть хоть 1 день в месяце
                    calendarRv.addView(R.id.days, rowRv);
                }
            }

            if (enabledHeader) {
                if (row > 1 || (column != 1 && columnsToDraw > 1)) {
                    calendarRv.setViewVisibility(R.id.prev_month_button, View.INVISIBLE);
                    calendarRv.setInt(R.id.prev_month_button, Constants.METHOD_SET_MIN_WIDTH, 1);
                    calendarRv.setTextViewTextSize(R.id.prev_month_button, COMPLEX_UNIT_SP, monthRowTextSize);
                } else {
                    calendarRv.setInt(R.id.prev_month_button, Constants.METHOD_SET_MIN_WIDTH, ImageUtils.Dip2Px(res, 17));
                    calendarRv.setTextViewText(R.id.prev_month_button, res.getText(R.string.previous_month_arrow));
                    calendarRv.setTextViewTextSize(R.id.prev_month_button, COMPLEX_UNIT_SP, monthRowTextSize);
                    calendarRv.setInt(R.id.prev_month_button, Constants.METHOD_SET_BACKGROUND_RES, R.drawable.cell_day);
                    calendarRv.setOnClickPendingIntent(R.id.prev_month_button, PendingIntent.getBroadcast(context, appWidgetId,
                            new Intent(context, WidgetCalendar.class)
                                    .setAction(Constants.ACTION_PREVIOUS_MONTH)
                                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                            , PendingIntent.FLAG_ONE_SHOT | PendingIntent.FLAG_IMMUTABLE));
                }

                if (row > 1 || (column < columnsToDraw && columnsToDraw > 1)) {
                    calendarRv.setViewVisibility(R.id.next_month_button, View.INVISIBLE);
                    calendarRv.setInt(R.id.next_month_button, Constants.METHOD_SET_MIN_WIDTH, 1);
                    calendarRv.setTextViewTextSize(R.id.next_month_button, COMPLEX_UNIT_SP, monthRowTextSize);
                } else {
                    calendarRv.setInt(R.id.next_month_button, Constants.METHOD_SET_MIN_WIDTH, ImageUtils.Dip2Px(res, 17));
                    calendarRv.setTextViewText(R.id.next_month_button, res.getText(R.string.next_month_arrow));
                    calendarRv.setTextViewTextSize(R.id.next_month_button, COMPLEX_UNIT_SP, monthRowTextSize);
                    calendarRv.setInt(R.id.next_month_button, Constants.METHOD_SET_BACKGROUND_RES, R.drawable.cell_day);
                    calendarRv.setOnClickPendingIntent(R.id.next_month_button, PendingIntent.getBroadcast(context, appWidgetId,
                            new Intent(context, WidgetCalendar.class)
                                    .setAction(Constants.ACTION_NEXT_MONTH)
                                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                            , PendingIntent.FLAG_ONE_SHOT | PendingIntent.FLAG_IMMUTABLE));
                }

                calendarRv.setInt(R.id.month_label, Constants.METHOD_SET_BACKGROUND_RES, R.drawable.cell_day);
                if (!DeviceTools.isWidgetSupportConfig() && row == 1 && column == columnsToDraw) {
                    Intent intentConfig = new Intent(context, WidgetCalendarConfigureActivity.class);
                    intentConfig.setAction(Constants.ACTION_LAUNCH);
                    intentConfig.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId);
                    calendarRv.setOnClickPendingIntent(R.id.month_label, PendingIntent.getActivity(context, appWidgetId, intentConfig, PendingIntent.FLAG_IMMUTABLE));
                } else {
                    calendarRv.setOnClickPendingIntent(R.id.month_label, PendingIntent.getBroadcast(context, appWidgetId,
                            new Intent(context, WidgetCalendar.class)
                                    .setAction(Constants.ACTION_RESET_MONTH)
                                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                            , PendingIntent.FLAG_ONE_SHOT | PendingIntent.FLAG_IMMUTABLE));
                }
            }

            @SuppressLint("DiscouragedApi") int id = res.getIdentifier(Constants.RES_TYPE_CALENDAR + row + "x" + column, Constants.RES_TYPE_ID, context.getPackageName());
            if (id != 0) rv.addView(id, calendarRv);

        } catch (Exception e) {
            Log.e(TAG, e.getMessage(), e);
            ToastExpander.showDebugMsg(context, StringUtils.getMethodName(3) + ": " + e);
        }
    }

    /** Построение ячейки дня календаря
     * @param cal Дата
     * @param thisMonth Текущий месяц
     * @param appWidgetId Id виджета
     * @param calFirstDay Первый день календаря в виджете
     * @param calLastDay Последний день календаря в виджете
     * @return Ячейка дня
     */
    private RemoteViews composeDayCell(Calendar cal, @JdkConstants.CalendarMonth int thisMonth,
                                       int appWidgetId, Calendar calFirstDay, Calendar calLastDay) {
        RemoteViews cellRv = null;

        try {

            boolean inMonth = cal.get(Calendar.MONTH) == thisMonth;
            boolean inYear = cal.get(Calendar.YEAR) == todayYear;
            boolean isToday = inYear && inMonth && (cal.get(Calendar.DAY_OF_YEAR) == today);
            @ColorInt Integer color;

            //Рамка
            cellRv = new RemoteViews(context.getPackageName(), R.layout.cell_day);
            if (isToday) {
                color = Color.alpha(colorToday) == 0 ? colorCommon : colorToday;
                //todo: сделать различные варианты выделения "сегодня": рамка, подчёркивание
                cellRv.setInt(R.id.cell_day, Constants.METHOD_SET_BACKGROUND_RES, R.drawable.cell_today);
                atLeastOneDayInMonth = true;
            } else if (inMonth) {
                color = colorCommon;
                cellRv.setInt(R.id.cell_day, Constants.METHOD_SET_BACKGROUND_RES, R.drawable.cell_day_this_month);
                atLeastOneDayInMonth = true;
            } else {
                color = colorCommonOutMonth;
                cellRv.setInt(R.id.cell_day, Constants.METHOD_SET_BACKGROUND_RES, R.drawable.cell_day);
            }

            cellRv.setTextViewTextSize(android.R.id.text1, COMPLEX_UNIT_SP, Constants.WIDGET_TEXT_SIZE_TINY * fontMagnify_Days);

            //Цвет дня
            String dateToCompose = Objects.requireNonNull(ContactsEvents.sdf_java.get()).format(cal.getTime());
            List<ContactsEvents.DayType> dayTypes = eventsData.getDayTypes(dateToCompose, prefOtherEvents);

            boolean isColoredByEvent = false;
            SpannableStringBuilder sbColorDots = new SpannableStringBuilder();
            int countColorDots = 0;

            if (!dayTypes.isEmpty()) {
                if (colorizeDays) {
                    int maxTypeIndex = -1;
                    for (ContactsEvents.DayType dayType : dayTypes) {
                        if (dayType.type != ContactsEvents.DayType.Type.Common) {
                            if (prefOtherEvents.indexOf(dayType.sourceId) > maxTypeIndex) {
                                Integer colorOfDay;
                                if (inMonth) {
                                    colorOfDay = eventsColorsInMonth.get(dayType.sourceId);
                                } else {
                                    colorOfDay = eventsColorsOutMonth.get(dayType.sourceId);
                                }
                                if (colorOfDay == null) continue;

                                if (dayType.type == ContactsEvents.DayType.Type.Workday) { //Рабочий в выходной день
                                    isColoredByEvent = true;
                                    maxTypeIndex = prefOtherEvents.indexOf(dayType.sourceId);
                                    continue;
                                }
                                if (Color.alpha(colorOfDay) > 0) { //Цвет дня не полностью прозрачный
                                    isColoredByEvent = true;
                                    maxTypeIndex = prefOtherEvents.indexOf(dayType.sourceId);
                                    color = colorOfDay;
                                    if (dayType.type == ContactsEvents.DayType.Type.Holiday)
                                        break; //Нашли праздник
                                }
                            }
                        }
                    }
                }

                if (enableColorDots) {
                    List<Integer> existColors = new ArrayList<>();

                    for (ContactsEvents.DayType dayType : dayTypes) {
                        Integer colorOfDay = inMonth ? eventsColorsInMonth.get(dayType.sourceId) : eventsColorsOutMonth.get(dayType.sourceId);
                        if (colorOfDay == null) continue;

                        if (Color.alpha(colorOfDay) > 0 && !existColors.contains(colorOfDay)) {
                            int start = sbColorDots.length();
                            sbColorDots.append(eventColorDot);
                            int end = sbColorDots.length();

                            // Красим точку
                            sbColorDots.setSpan(new ForegroundColorSpan(colorOfDay), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                            // Задаем размер точки
                            sbColorDots.setSpan(new AbsoluteSizeSpan(Constants.WIDGET_DOTS_SIZE, true), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);

                            // Если выбран символ горизонтальной плашки, сжимаем его по горизонтали в 1.5 раза
                            if ("▄".equals(eventColorDot)) {
                                sbColorDots.setSpan(new android.text.style.ScaleXSpan(0.65f), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                            }

                            existColors.add(colorOfDay);
                            countColorDots++;
                        }
                    }
                }
            }

            if (enabledFillDays || inMonth) {
                // Цветные точки
                if (countColorDots > 0) {
                    cellRv.setViewVisibility(R.id.text_dots, View.VISIBLE);
                    cellRv.setTextViewText(R.id.text_dots, sbColorDots);
                } else {
                    cellRv.setViewVisibility(R.id.text_dots, View.GONE);
                }
            }

            if (!isColoredByEvent && colorizeSaturdays && cal.get(Calendar.DAY_OF_WEEK) == Calendar.SATURDAY) {
                if (inMonth) {
                    color = eventsColorsInMonth.get(res.getString(R.string.widget_config_month_events_saturday_id));
                } else {
                    color = eventsColorsOutMonth.get(res.getString(R.string.widget_config_month_events_saturday_id));
                }
            } else if (!isColoredByEvent && colorizeSundays && cal.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY) {
                if (inMonth) {
                    color = eventsColorsInMonth.get(res.getString(R.string.widget_config_month_events_sunday_id));
                } else {
                    color = eventsColorsOutMonth.get(res.getString(R.string.widget_config_month_events_sunday_id));
                }
            }

            // --- НАЧАЛО БЛОКА ФОНОВ И ЦВЕТА ТЕКСТА ---

            // 1. Проверяем, есть ли кастомный цвет заливки дня (только для дней текущего месяца)
            int customDayBgColor = 0;
            if (inMonth) {
                String storedColorValue = eventsData.getDayInfo(dateToCompose);
                if (!storedColorValue.isEmpty()) {
                    try {
                        customDayBgColor = Integer.parseInt(storedColorValue);
                    } catch (NumberFormatException ignored) { /**/ }
                }
            }

            // 2. Управляем рамкой / сеткой через grid_overlay
            boolean isTodayTransparent = isToday && Color.alpha(colorToday) == 0;
            if (inMonth && (enableGrid || isTodayTransparent)) {
                cellRv.setViewVisibility(R.id.grid_overlay, View.VISIBLE);
                int gridRes;
                if (isTodayTransparent && enableGrid) {
                    // Если сетка включена и "Сегодня" прозрачный — выделяем жёлтой рамкой
                    // (а если сама сетка уже жёлтая — берём оранжевую для контраста)
                    if (colorGrid == ContextCompat.getColor(context, R.color.widget_calendar_grid_yellow)) {
                        gridRes = R.drawable.widget_calendar_cell_bright_orange;
                    } else {
                        gridRes = R.drawable.widget_calendar_cell_bright_yellow;
                    }
                } else {
                    gridRes = getGridDrawable(colorGrid);
                }
                cellRv.setInt(R.id.grid_overlay, Constants.METHOD_SET_BACKGROUND_RES, gridRes);
            } else {
                cellRv.setViewVisibility(R.id.grid_overlay, View.GONE);
            }

            // Сбрасываем старые внутренние фоны текстовых полей
            cellRv.setInt(android.R.id.text1, Constants.METHOD_SET_BACKGROUND_COLOR, 0);
            cellRv.setInt(R.id.text_dots, Constants.METHOD_SET_BACKGROUND_COLOR, 0);

            // Итоговый цвет символа луны
            @ColorInt int currentMoonColor = inMonth ? colorMoon :
                    Color.argb(Constants.WIDGET_CALENDAR_OUT_MONTH_TINT, Color.red(colorMoon), Color.green(colorMoon), Color.blue(colorMoon));

            // 3. Определяем итоговый фон ячейки (cell_day) и контрастный цвет текста
            if (isToday && !isTodayTransparent) {
                // "Сегодня" с непрозрачным цветом — заливаем цветом "сегодня" (приоритет над кастомным фоном события)
                cellRv.setInt(R.id.cell_day, Constants.METHOD_SET_BACKGROUND_COLOR, colorToday);

                if (Color.red(colorToday) + Color.green(colorToday) + Color.blue(colorToday) > 180 * 3) {
                    cellRv.setTextColor(android.R.id.text1, res.getColor(R.color.black));
                    cellRv.setTextColor(R.id.text_dots, res.getColor(R.color.black));
                    currentMoonColor = res.getColor(R.color.black);
                } else {
                    cellRv.setTextColor(android.R.id.text1, res.getColor(R.color.white));
                    cellRv.setTextColor(R.id.text_dots, res.getColor(R.color.white));
                    if (colorToday == currentMoonColor) {
                        currentMoonColor = res.getColor(R.color.white);
                    }
                }
            } else {
                // Либо обычный день, либо "Сегодня" с прозрачным фоном
                if (inMonth && customDayBgColor != 0) {
                    // Красим кастомным цветом дня
                    cellRv.setInt(R.id.cell_day, Constants.METHOD_SET_BACKGROUND_COLOR, customDayBgColor);

                    // Корректируем цвет цифры, если совпадает с фоном
                    if (color != null && customDayBgColor == color) {
                        if (Color.red(color) + Color.green(color) + Color.blue(color) > 180 * 3) {
                            color = ImageUtils.addColorValue(color, -50);
                        } else {
                            color = ImageUtils.addColorValue(color, 50);
                        }
                    }

                    // Если заливка совпадает с цветом луны или слишком светлая — делаем луну тёмной
                    if (customDayBgColor == currentMoonColor || (Color.red(customDayBgColor) + Color.green(customDayBgColor) + Color.blue(customDayBgColor) > 180 * 3)) {
                        currentMoonColor = res.getColor(R.color.black);
                    }
                } else {
                    // Очищаем фон ячейки
                    cellRv.setInt(R.id.cell_day, Constants.METHOD_SET_BACKGROUND_COLOR, 0);
                }

                // Цвет текста: если это прозрачный "Сегодня" без кастомного цвета события — берём colorCommon (или цвет события/выходного)
                if (isTodayTransparent) {
                    @ColorInt int todayTextColor = (isColoredByEvent || colorizeSaturdays || colorizeSundays) && color != null ? color : colorCommon;
                    cellRv.setTextColor(android.R.id.text1, todayTextColor);
                } else if (color != null) {
                    cellRv.setTextColor(android.R.id.text1, color);
                }
            }

            // --- КОНЕЦ БЛОКА ФОНОВ ---

            // Формируем текст ячейки (префикс фазы луны + число месяца)
            if (enabledFillDays || inMonth) {
                cellRv.setTextViewText(android.R.id.text1, Integer.toString(cal.get(Calendar.DAY_OF_MONTH)));

                if (enableMoonPhases) {
                    String moonSymbol = getKeyMoonPhaseSymbol(cal.getTimeInMillis());
                    if (!moonSymbol.isEmpty()) {
                        if (moonSymbol.equals("◯")) moonSymbol += "\u200A"; //Чуть-чуть не вмещается
                        cellRv.setViewVisibility(R.id.text_prefix, View.VISIBLE);
                        cellRv.setTextViewText(R.id.text_prefix, moonSymbol);
                        cellRv.setTextColor(R.id.text_prefix, currentMoonColor);
                        cellRv.setTextViewTextSize(R.id.text_prefix, COMPLEX_UNIT_SP,
                                Constants.WIDGET_TEXT_SIZE_TINY * fontMagnify_Days * fontMagnify_Moon);
                    } else if (!isToday) {
                        // Вставляем прозрачный символ для точного попиксельного выравнивания столбца
                        cellRv.setViewVisibility(R.id.text_prefix, View.VISIBLE);
                        cellRv.setTextViewText(R.id.text_prefix, "●");
                        cellRv.setTextColor(R.id.text_prefix, Color.TRANSPARENT);
                        cellRv.setTextViewTextSize(R.id.text_prefix, COMPLEX_UNIT_SP,
                                Constants.WIDGET_TEXT_SIZE_TINY * fontMagnify_Days * fontMagnify_Moon);
                    } else {
                        cellRv.setViewVisibility(R.id.text_prefix, View.GONE);
                    }
                } else {
                    cellRv.setViewVisibility(R.id.text_prefix, View.GONE);
                }
            } else {
                cellRv.setViewVisibility(R.id.text_prefix, View.GONE);
            }

            //Реакция на нажатие
            if (enabledFillDays || inMonth) {
                PendingIntent pendingIntent = getAction(context, appWidgetId, prefOtherEvents, cal, dayTypes, calFirstDay, calLastDay);
                if (pendingIntent != null) {
                    cellRv.setOnClickPendingIntent(R.id.cell_day, pendingIntent);
                }
            }

        } catch (Exception e) {
            Log.e(TAG, e.getMessage(), e);
            ToastExpander.showDebugMsg(context, StringUtils.getMethodName(3) + ": " + e);
        }
        return cellRv;
    }

    /**
     * Возвращает намерение (действие), которое необходимо выполнить по нажатию на день календаря
     *
     * @param context         Контекст виджета
     * @param appWidgetId     Id виджета
     * @param prefOtherEvents Список источников, откуда брать события
     * @param cal             Дата
     * @param dayTypes        Типы дней (если не пусто - есть праздники в этот день)
     * @param calFirstDay     Первый день календаря в виджете
     * @param calLastDay      Последний день календаря в виджете
     * @return Действие, которое необходимо выполнить
     */
    private PendingIntent getAction(Context context, int appWidgetId, ArrayList<String> prefOtherEvents,
                                    Calendar cal, List<ContactsEvents.DayType> dayTypes, Calendar calFirstDay, Calendar calLastDay) {
        PendingIntent pendingIntent = null;

        try {

            int action;
            if (!dayTypes.isEmpty()) {
                action = prefOnClickHolidays;
            } else {
                action = prefOnClickCommon;
            }

            if (action == Constants.onClick_Popup) {
                String dayInfo = eventsData.getResources().getString(R.string.month_event_empty);
                List<String> allEventsThisDay = eventsData.getDayInfo(Objects.requireNonNull(ContactsEvents.sdf_java.get()).format(cal.getTime()), prefOtherEvents, eventsColorsInMonth);

                // Аналогичный блок есть в WidgetCalendarPopup#updateDayData
                if (!allEventsThisDay.isEmpty()) {
                    //Подставляем в годовщину свадьбы её название
                    final String weddingPrefix = Constants.eventTitleFavoritePrefix.concat(eventsData.getResources().getString(R.string.event_type_anniversary));
                    final String birthdayPrefix = Constants.eventTitleFavoritePrefix.concat(eventsData.getResources().getString(R.string.event_type_birthday));
                    //todo: если в один день и один год больше одной свадьбы - сцепляем такие события в одно (фио через запятую)
                    for (int i = 0; i < allEventsThisDay.size(); i++) {
                        String event = allEventsThisDay.get(i);
                        int indParOpen = event.lastIndexOf(" (");
                        int indParClose = event.lastIndexOf(")");
                        if (indParOpen > -1 && indParClose > -1) {
                            int indMinus = event.indexOf("-", indParOpen);
                            if (event.contains(weddingPrefix)) {
                                //Подставляем в годовщину свадьбы её название
                                String strYear = event.substring(indParOpen + " (".length(), indParClose);
                                try {
                                    int year = Integer.parseInt(strYear);
                                    String anCaption = StringUtils.getWeddingName(cal.get(Calendar.YEAR) - year, eventsData.getContext(), eventsData.getResources());
                                    if (StringUtils.hasContent(anCaption)) {
                                        allEventsThisDay.set(i, event.concat(" (").concat(anCaption)
                                                .concat(")"));
                                    }
                                } catch (NumberFormatException ignored) { /**/ }
                            } else if (indMinus == -1 && !event.contains(birthdayPrefix)) {
                                //Если событие на один день - удаляем год в скобках
                                allEventsThisDay.set(i, event.substring(0, indParOpen));
                            }
                        }
                    }

                    dayInfo = TextUtils.join(Constants.HTML_BR, allEventsThisDay);
                }

                Intent intent = new Intent(context, WidgetCalendarPopup.class);

                intent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId);
                intent.putExtra(Constants.EXTRA_DAY_CAPTION,  eventsData.getResources().getString(R.string.month_event_popup_prefix)
                        .concat(AppDateUtils.getDateFormatted(Objects.requireNonNull(ContactsEvents.sdf_DDMMYYYY.get()).format(cal.getTime()),
                                ContactsEvents.FormatDate.WithYear, eventsData.preferences_date_format, eventsData.getContext(),
                                eventsData.getResources(), eventsData.currentLocale))
                        .concat(sdfWeekDay.format(cal.getTime())));
                intent.putExtra(Constants.EXTRA_DAY_INFO, dayInfo);
                intent.putExtra(Constants.EXTRA_VALUES, Long.toString(cal.getTimeInMillis()));
                intent.putStringArrayListExtra(Constants.EXTRA_LIST, prefOtherEvents);
                intent.putExtra(Constants.EXTRA_MAP, eventsColorsInMonth);
                intent.putExtra(Constants.EXTRA_DAY1, calFirstDay);
                intent.putExtra(Constants.EXTRA_DAY2, calLastDay);
                intent.putExtra(res.getString(R.string.widget_config_elements_moon_phases), enableMoonPhases);

                //Чтобы похожие intent разных виджетов отличались для системы
                Uri data = Uri.parse("calendar://" + appWidgetId + "/" +
                        cal.get(Calendar.YEAR) + "/" + cal.get(Calendar.DAY_OF_YEAR));
                intent.setData(data);

                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                pendingIntent = PendingIntent.getActivity(context, appWidgetId, intent,
                        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

            } else if (action == Constants.onClick_Calendar) {
                Uri.Builder builder = CalendarContract.CONTENT_URI.buildUpon();
                builder.appendPath(Constants.QUERY_PARAM_TIME);
                builder.appendPath(Long.toString(cal.getTimeInMillis()));
                Intent intentCalendar = new Intent(Intent.ACTION_VIEW, builder.build());
                intentCalendar.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);

                // Находим пакет основного системного календаря
                PackageManager pm = context.getPackageManager();
                Intent mainCalendarIntent = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_CALENDAR);
                List<ResolveInfo> resolveInfoList = pm.queryIntentActivities(mainCalendarIntent, 0);

                if (!resolveInfoList.isEmpty()) {
                    // Берем первое приложение из списка (это и есть дефолтный календарь системы)
                    String defaultCalendarPackage = resolveInfoList.get(0).activityInfo.packageName;
                    intentCalendar.setPackage(defaultCalendarPackage);
                }

                pendingIntent = PendingIntent.getActivity(context, appWidgetId, intentCalendar,
                        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            }

        } catch (Exception e) {
            Log.e(TAG, e.getMessage(), e);
            ToastExpander.showDebugMsg(context, StringUtils.getMethodName(3) + ": " + e);
        }
        return pendingIntent;
    }

    private void initColorMaps() {
        if (colorGridMap == null) {
            colorGridMap = new SparseIntArray(3);
            colorGridMap.put(ContextCompat.getColor(context, R.color.widget_calendar_grid_white), R.drawable.widget_calendar_cell_white);
            colorGridMap.put(ContextCompat.getColor(context, R.color.widget_calendar_grid_black), R.drawable.widget_calendar_cell_black);
            colorGridMap.put(ContextCompat.getColor(context, R.color.widget_calendar_grid_yellow), R.drawable.widget_calendar_cell_yellow);
            colorGridMap.put(ContextCompat.getColor(context, R.color.widget_calendar_grid_orange), R.drawable.widget_calendar_cell_orange);
        }
    }

    private int getGridDrawable(@ColorInt int color) {
        initColorMaps();
        int res = colorGridMap.get(color);
        return res != 0 ? res : R.drawable.widget_calendar_cell_white;
    }

    private double getMoonPhase(long timeMillis) {
        long diff = timeMillis - KNOWN_NEW_MOON_MS;
        double phase = (diff % SYNODIC_MONTH_MS) / SYNODIC_MONTH_MS;
        if (phase < 0) {
            phase += 1.0;
        }
        return phase;
    }

    private String getKeyMoonPhaseSymbol(long dayStartMillis) {
        double startPhase = getMoonPhase(dayStartMillis);
        double endPhase = getMoonPhase(dayStartMillis + ONE_DAY_MS - 1);

        if (startPhase > endPhase) {
            return "◯"; // ◯ Новолуние (тёмный диск с контуром)
        }
        if (startPhase <= 0.25 && endPhase > 0.25) {
            //noinspection UnnecessaryUnicodeEscape
            return "\u263D\uFE0E"; // ☽ Первая четверть (растущая, освещена справа)
        }
        if (startPhase <= 0.50 && endPhase > 0.50) {
            return "⬤"; // ⬤ Полнолуние (полностью закрашенный диск)
        }
        if (startPhase <= 0.75 && endPhase > 0.75) {
            //noinspection UnnecessaryUnicodeEscape
            return "\u263E\uFE0E"; // ☾ Последняя четверть (убывающая, освещена слева)
        }
        return "";
    }

}
