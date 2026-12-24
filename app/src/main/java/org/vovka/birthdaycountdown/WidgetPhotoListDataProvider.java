/*
 * *
 *  * Created by Vladimir Belov on 24.12.2026, 15:47
 *  * Copyright (c) 2018 - 2026. All rights reserved.
 *  * Last modified 24.12.2026, 15:21
 *
 */

package org.vovka.birthdaycountdown;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProviderInfo;
import android.content.Context;
import android.content.Intent;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.util.SparseArray;
import android.util.SparseIntArray;
import android.util.TypedValue;
import android.view.View;
import android.widget.RemoteViews;
import android.widget.RemoteViewsService;

import androidx.annotation.ColorInt;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.text.HtmlCompat;

import org.vovka.birthdaycountdown.utils.AppDateUtils;
import org.vovka.birthdaycountdown.utils.ImageUtils;
import org.vovka.birthdaycountdown.utils.PhotoParams;
import org.vovka.birthdaycountdown.utils.StringUtils;
import org.vovka.birthdaycountdown.utils.WidgetPhotoBudget;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * WidgetPhotoListDataProvider предоставляет данные для спискового виджета с фото {@link WidgetPhotoList}.
 * Он реализует интерфейс {@link RemoteViewsService.RemoteViewsFactory} для предоставления данных ListView виджета.
 * Он получает данные о событиях, обрабатывает их и предоставляет отформатированные данные и изображения для отображения в виджете.
 */
public class WidgetPhotoListDataProvider implements RemoteViewsService.RemoteViewsFactory {

    private static final String TAG = "PhotoListDataProvider";
    final List<String> eventListView = new ArrayList<>();
    final Context context;
    private Resources localizedResources;
    final int widgetID;
    int widgetWidth;
    List<String> widgetPref;
    private List<String> widgetPref_eventInfo = new ArrayList<>();
    int widgetPref_onClick = 0;
    private boolean showDividers = false;
    @ColorInt
    private int colorWidgetBorder = 0;
    ContactsEvents eventsData;
    private long lastFreshCheckMs = 0;

    /** Параметры фото (рассчитываются через WidgetPhotoBudget) */
    private PhotoParams photoParams;

    // Учёт памяти фото
    private final SparseIntArray photoBytesAtPos = new SparseIntArray();
    private final SparseArray<Bitmap> photoCache = new SparseArray<>();
    private long photoUsedBytes = 0; // бюджетный счётчик, по позициям: photoUsedBytes - prevBytes + bytes
    private String lastPrefSignature = "";
    private int viewCallCount = 0;
    //private long viewBytesTotal = 0; // сырой счётчик отданных байт за все вызовы, диагностика
    private int cacheHit = 0, cacheMiss = 0;
    private long lastDataVersion = 0;
    private String widgetTypeCached = null;

    public WidgetPhotoListDataProvider(Context context, Intent intent) {
        this.context = context;
        this.widgetID = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID);
    }

    @Override
    public RemoteViews getViewAt(int position) {

        ensureFreshThrottled();
        RemoteViews views = new RemoteViews(this.context.getPackageName(), R.layout.widgetlist_photo_item);

        // Сброс фото. Иначе при исключении ниже хост покажет битмап предыдущего элемента.
        views.setImageViewBitmap(R.id.eventPhoto, null);
        views.setViewVisibility(R.id.eventPhoto, View.GONE);

        if (eventsData == null || widgetPref == null || localizedResources == null) return views;

        try {

            //Размер
            views.setTextViewTextSize(R.id.eventCaption, TypedValue.COMPLEX_UNIT_SP,
                    ImageUtils.getSizeForWidgetElement(widgetPref, 1, Constants.WIDGET_TEXT_SIZE_SMALL, 1.2));
            views.setTextViewTextSize(R.id.eventDetails, TypedValue.COMPLEX_UNIT_SP,
                    ImageUtils.getSizeForWidgetElement(widgetPref, 1, Constants.WIDGET_TEXT_SIZE_TINY, 1.2));

            if (eventListView.size() < position + 1) return views;

            //Информация о событии
            String eventInfo = eventListView.get(position);
            String[] singleEventArray = eventInfo.split(Constants.STRING_EOT, -1);
            String colorDate = String.format("%06x", (eventsData.preferences_widgets_color_event_far & 0x00ffffff));

            if (singleEventArray.length < ContactsEvents.Position_attrAmount) {

                views.setTextViewText(R.id.eventCaption, eventInfo);

            } else {

                //Цвет даты события
                String eventDistance = singleEventArray[ContactsEvents.Position_eventDistance];
                int eventDistance_Days;
                try {
                    eventDistance_Days = Integer.parseInt(eventDistance);
                } catch (Exception e) {
                    eventDistance_Days = 365;
                }

                try {
                    if (eventDistance_Days == 0) { //Сегодня

                        colorDate = String.format("%06x", (eventsData.preferences_widgets_color_event_today & 0x00ffffff));

                    } else if (eventDistance_Days >= 1 && eventDistance_Days <= eventsData.preferences_widgets_days_event_soon) { //Скоро

                        colorDate = String.format("%06x", (eventsData.preferences_widgets_color_event_soon & 0x00ffffff));

                    }
                } catch (Resources.NotFoundException nfe) { /**/ }
                final boolean colorizeEntireRow = widgetPref_eventInfo.contains(localizedResources.getString(R.string.pref_EventInfo_ColorizeEntireRow_ID));

                //Заголовок
                final String eventKey = eventsData.getEventKey(singleEventArray);
                final String eventKeyWithRawId = eventsData.getEventKeyWithRawId(singleEventArray);
                String eventCaption = StringUtils.getFullName(singleEventArray, eventsData.preferences_name_format);

                //Иконка избранного
                if (widgetPref_eventInfo.contains(localizedResources.getString(R.string.pref_EventInfo_FavIcon_ID))) {
                    if (eventsData.checkIsFavoriteEvent(eventKey, eventKeyWithRawId, singleEventArray[ContactsEvents.Position_starred])) {
                        eventCaption = eventCaption
                                .concat(" ")
                                .concat(StringUtils.substringBefore(localizedResources.getString(R.string.pref_EventInfo_FavIcon), " "));
                    }
                }
                if (colorizeEntireRow) {
                    views.setTextViewText(R.id.eventCaption, HtmlCompat.fromHtml(
                                    Constants.HTML_COLOR_START + colorDate + Constants.HTML_COLOR_MIDDLE + eventCaption + Constants.HTML_COLOR_END
                            , HtmlCompat.FROM_HTML_MODE_LEGACY));
                } else {
                    views.setTextViewText(R.id.eventCaption, eventCaption);
                }
                views.setTextColor(R.id.eventCaption, eventsData.preferences_widgets_color_default);

                StringBuilder sbDetails = new StringBuilder();

                //Организация и должность
                if (widgetPref_eventInfo.contains(localizedResources.getString(R.string.pref_EventInfo_Organization_ID))) {
                    final String contactOrganization = StringUtils.getNotNullString(singleEventArray[ContactsEvents.Position_organization]).trim();
                    if (!contactOrganization.isEmpty()) sbDetails.append(contactOrganization.trim());
                }
                if (widgetPref_eventInfo.contains(localizedResources.getString(R.string.pref_EventInfo_JobTitle_ID))) {
                    final String positionJobTitle = singleEventArray[ContactsEvents.Position_title];
                    if (!TextUtils.isEmpty(positionJobTitle)) {
                        if (sbDetails.length() > 0) sbDetails.append(", ");
                        sbDetails.append(positionJobTitle.trim());
                    }
                }

                //Иконка
                boolean isEventTypeIcon = false;
                if (widgetPref_eventInfo.isEmpty() ? eventsData.preferences_widgets_event_info.contains(localizedResources.getString(R.string.pref_EventInfo_EventEmoji_ID))
                        : widgetPref_eventInfo.contains(localizedResources.getString(R.string.pref_EventInfo_EventEmoji_ID))) {
                    if (sbDetails.length() > 0) sbDetails.append(Constants.HTML_BR);
                    sbDetails.append(singleEventArray[ContactsEvents.Position_eventEmoji]).append(" ");
                    isEventTypeIcon = true;
                }

                //Наименование события и возраст
                boolean isLabel = false;
                if (widgetPref_eventInfo.contains(localizedResources.getString(R.string.pref_EventInfo_EventCaption_ID))) {
                    if (sbDetails.length() > 0 && !isEventTypeIcon) sbDetails.append(Constants.HTML_BR);
                    sbDetails.append(singleEventArray[ContactsEvents.Position_eventCaption]);
                    if (widgetPref_eventInfo.contains(localizedResources.getString(R.string.pref_EventInfo_EventLabel_ID))) {
                        if (StringUtils.hasContent(singleEventArray[ContactsEvents.Position_eventLabel])) {
                            sbDetails
                                    .append(" (")
                                    .append(singleEventArray[ContactsEvents.Position_eventLabel])
                                    .append(")");
                            isLabel = true;
                        }
                    }
                } else if (widgetPref_eventInfo.contains(localizedResources.getString(R.string.pref_EventInfo_EventLabel_ID))) {
                    if (StringUtils.hasContent(singleEventArray[ContactsEvents.Position_eventLabel])) {
                        sbDetails.append(singleEventArray[ContactsEvents.Position_eventLabel]);
                        isLabel = true;
                    }
                }
                if (StringUtils.hasContent(singleEventArray[ContactsEvents.Position_age_caption])) {
                    if (widgetPref_eventInfo.isEmpty() ? eventsData.preferences_widgets_event_info.contains(localizedResources.getString(R.string.pref_EventInfo_Age_ID))
                            : widgetPref_eventInfo.contains(localizedResources.getString(R.string.pref_EventInfo_Age_ID))) {
                        if ((widgetPref_eventInfo.contains(localizedResources.getString(R.string.pref_EventInfo_EventCaption_ID)) || isLabel))
                            sbDetails.append(": ");
                        sbDetails.append(singleEventArray[ContactsEvents.Position_age_caption]);
                    }
                }
                //Дата исходного события
                boolean showOriginalDate = widgetPref_eventInfo.contains(localizedResources.getString(R.string.pref_EventInfo_EventDate_Original_ID));
                final boolean showOriginalYear = widgetPref_eventInfo.contains(localizedResources.getString(R.string.pref_EventInfo_EventYear_Original_ID));
                if (showOriginalDate || showOriginalYear) {
                    String eventDateFirstTime = singleEventArray[ContactsEvents.Position_eventDateFirstTime];
                    if (showOriginalDate) {
                        Date eventDate = null;
                        try {
                            eventDate = Objects.requireNonNull(ContactsEvents.sdf_DDMM.get()).parse(eventDateFirstTime.substring(0, 5));
                        } catch (ParseException ignored) { /**/ }
                        if (eventDate != null) {
                            if (sbDetails.length() > 0) sbDetails.append(Constants.HTML_BR);
                            final SimpleDateFormat sdfOut = new SimpleDateFormat(eventsData.preferences_date_format == 3 || eventsData.preferences_date_format == 5 ?
                                    Constants.DATE_MMMM_D : Constants.DATE_D_MMMM, Locale.forLanguageTag(eventsData.currentLocale));
                            sdfOut.setLenient(false);
                            sbDetails.append(sdfOut.format(eventDate));
                        } else {
                            showOriginalDate = false;
                        }
                    }
                    if (showOriginalYear) {
                        if (eventDateFirstTime != null && eventDateFirstTime.length() > 6) {
                            if (showOriginalDate) {
                                sbDetails.append(" ").append(eventDateFirstTime.substring(6));
                            } else {
                                if (sbDetails.length() > 0) sbDetails.append(Constants.HTML_BR);
                                sbDetails.append(eventDateFirstTime.substring(6));
                            }
                        }
                    }
                }
                //Текущий возраст
                if (widgetPref_eventInfo.contains(localizedResources.getString(R.string.pref_EventInfo_CurrentAge_ID)) && !singleEventArray[ContactsEvents.Position_eventDistance].equals("0")) {
                    final String currentAge = singleEventArray[ContactsEvents.Position_age_current];
                    if (!TextUtils.isEmpty(currentAge)) {
                        if (sbDetails.length() > 0) sbDetails.append(Constants.HTML_BR);
                        int ind = currentAge.indexOf(" (");
                        sbDetails.append(ind != -1 ? currentAge.substring(0, ind) : currentAge);
                    }
                }

                //Знак зодиака и животное в восточном календаре
                String eventSubType = singleEventArray[ContactsEvents.Position_eventSubType];

                if (eventSubType.equals(Constants.EventType_BirthDay) || eventSubType.equals(Constants.EventType_5K)) {

                    String strZodiacInfo = "";
                    if (widgetPref_eventInfo.isEmpty() ? eventsData.preferences_widgets_event_info.contains(localizedResources.getString(R.string.pref_EventInfo_ZodiacSign_ID))
                            : widgetPref_eventInfo.contains(localizedResources.getString(R.string.pref_EventInfo_ZodiacSign_ID))) {
                        strZodiacInfo = singleEventArray[ContactsEvents.Position_zodiacSign].trim();
                    }

                    String strZodiacYearInfo = "";
                    if (widgetPref_eventInfo.isEmpty() ? eventsData.preferences_widgets_event_info.contains(localizedResources.getString(R.string.pref_EventInfo_ZodiacYear_ID))
                            : widgetPref_eventInfo.contains(localizedResources.getString(R.string.pref_EventInfo_ZodiacYear_ID))) {
                        strZodiacYearInfo = singleEventArray[ContactsEvents.Position_zodiacYear].trim();
                    }

                    if (!strZodiacInfo.isEmpty() || !strZodiacYearInfo.isEmpty()) {
                        if (sbDetails.length() > 0) sbDetails.append(Constants.HTML_BR);
                        sbDetails.append((strZodiacInfo.concat(" ").concat(strZodiacYearInfo)).trim());
                    }
                }

                //Срок до события и день недели
                final String[] eventDistanceText = singleEventArray[ContactsEvents.Position_eventDistanceText].split(Constants.REGEX_BAR, -1);
                final boolean showDistance = widgetPref_eventInfo.contains(localizedResources.getString(R.string.pref_EventInfo_DaysBeforeEvent_ID));
                final boolean showDayOfWeek = widgetPref_eventInfo.contains(localizedResources.getString(R.string.pref_EventInfo_EventDayOfWeek_ID));
                final boolean showEventDate = widgetPref_eventInfo.contains(localizedResources.getString(R.string.pref_EventInfo_EventDate_ID));
                final boolean showEventYear = widgetPref_eventInfo.contains(localizedResources.getString(R.string.pref_EventInfo_EventYear_ID));

                if ((showDistance || showDayOfWeek || showEventDate) && eventDistanceText.length >= 3) {
                    if (sbDetails.length() > 0) sbDetails.append(Constants.HTML_BR);

                    StringBuilder textDistance = new StringBuilder();
                    if (showDistance) textDistance.append(eventDistanceText[0]);
                    if (!singleEventArray[ContactsEvents.Position_eventDistance].equals("0")) {
                        if (showDayOfWeek) {
                            if (textDistance.length() > 0) textDistance.append(" ");
                            textDistance.append(eventDistanceText[1]);
                        }
                        if (showEventDate) {
                            if (textDistance.length() > 0) textDistance.append(", ");
                            textDistance.append(eventDistanceText[2]);
                        }
                        if (showEventYear) {
                            if (showEventDate) {
                                textDistance.append(" ").append(eventDistanceText[4]);
                            } else {
                                if (textDistance.length() > 0) textDistance.append(", ");
                                textDistance.append(eventDistanceText[4]);
                            }
                        }
                    }
                    sbDetails.append(Constants.HTML_COLOR_START).append(colorDate).append(Constants.HTML_COLOR_MIDDLE)
                            .append(textDistance).append(Constants.HTML_COLOR_END);
                }

                String eventDetails;
                if (colorizeEntireRow) {
                    eventDetails = Constants.HTML_COLOR_START + colorDate + Constants.HTML_COLOR_MIDDLE + sbDetails + Constants.HTML_COLOR_END;
                } else {
                    eventDetails = sbDetails.toString();
                }

                views.setTextViewText(R.id.eventDetails, HtmlCompat.fromHtml(eventDetails, HtmlCompat.FROM_HTML_MODE_LEGACY));
                views.setTextColor(R.id.eventDetails, eventsData.preferences_widgets_color_default);

                //Фото
                if (photoParams != null && photoParams.showPhotos && photoParams.sidePx > 0) {
                    Bitmap small = photoCache.get(position);
                    final boolean hit = small != null && !small.isRecycled() && small.getWidth() == photoParams.sidePx;
                    if (hit) {
                        cacheHit++;
                    } else {
                        cacheMiss++;
                        Bitmap photo = eventsData.getEventPhoto(eventInfo, true, true, false, photoParams.roundingFactor);
                        if (photo != null && photo.getWidth() > 0 && photo.getHeight() > 0) {
                            final int w = photoParams.sidePx;
                            final int h = Math.max(1, Math.round(photoParams.sidePx * (float) photo.getHeight() / photo.getWidth()));
                            small = Bitmap.createScaledBitmap(photo, w, h, true);
                            photoCache.put(position, small);
                        }
                    }
                    if (small != null) {
                        final int bytes = small.getAllocationByteCount();
                        viewCallCount++;

                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                            // API 35+: коллекция пушится целиком — считаем бюджет
                            final int prevBytes = photoBytesAtPos.get(position, 0);
                            if (photoUsedBytes - prevBytes + bytes <= photoParams.budgetBytes) {
                                photoUsedBytes = photoUsedBytes - prevBytes + bytes;
                                photoBytesAtPos.put(position, bytes);
                                views.setImageViewBitmap(R.id.eventPhoto, small);
                                views.setViewVisibility(R.id.eventPhoto, View.VISIBLE);
                            }
                        } else {
                            // API 31–34: ленивый хост, бюджет не применяем
                            views.setImageViewBitmap(R.id.eventPhoto, small);
                            views.setViewVisibility(R.id.eventPhoto, View.VISIBLE);
                        }

                        if (eventsData.preferences_debug_on && (!hit || viewCallCount % 100 == 0)) {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                                Log.i(TAG, "view#" + viewCallCount + " pos=" + position
                                        + " side=" + photoParams.sidePx + " bytes=" + bytes
                                        + " used=" + photoUsedBytes + "/" + photoParams.budgetBytes
                                        + " uniq=" + photoBytesAtPos.size()
                                        + (hit ? " HIT" : " MISS") + " h=" + cacheHit + " m=" + cacheMiss);
                            } else {
                                Log.i(TAG, "view#" + viewCallCount + " pos=" + position
                                        + " side=" + photoParams.sidePx + " bytes=" + bytes
                                        + " uniq=" + photoBytesAtPos.size()
                                        + (hit ? " HIT" : " MISS") + " h=" + cacheHit + " m=" + cacheMiss);
                            }
                        }
                    }
                }
            }

            final String eventDay = AppDateUtils.getDateFormatted(singleEventArray[ContactsEvents.Position_eventDateFirstTime],
                    ContactsEvents.FormatDate.WithYear, eventsData.preferences_date_format, eventsData.getContext(),
                    eventsData.getResources(), eventsData.currentLocale);
            String eventText = singleEventArray[ContactsEvents.Position_eventEmoji] +
                    " " +
                    Constants.HTML_COLOR_START + colorDate + Constants.HTML_COLOR_MIDDLE + eventDay + Constants.HTML_COLOR_END +
                    " " +
                    singleEventArray[ContactsEvents.Position_eventCaption] +
                    ": " +
                    StringUtils.getFullName(singleEventArray, eventsData.preferences_name_format);

            //Цвет разделителей списка
            if (showDividers && position < eventListView.size() - 1) {
                int alpha = Math.round(Color.alpha(colorWidgetBorder) * 0.38f);
                int dividerColor = Color.argb(alpha, Color.red(colorWidgetBorder), Color.green(colorWidgetBorder), Color.blue(colorWidgetBorder));
                views.setInt(R.id.item_divider, Constants.METHOD_SET_BACKGROUND_COLOR, dividerColor);
                views.setViewVisibility(R.id.item_divider, View.VISIBLE);
            } else {
                views.setViewVisibility(R.id.item_divider, View.GONE);
            }

            Intent clickIntent = new Intent();
            clickIntent.putExtra(Constants.EXTRA_CLICKED_EVENT, eventInfo);
            clickIntent.putExtra(Constants.EXTRA_CLICKED_TEXT, eventText);
            clickIntent.putExtra(Constants.EXTRA_CLICKED_PREFS, widgetPref_onClick);
            clickIntent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetID);
            views.setOnClickFillInIntent(R.id.eventEntry, clickIntent);

        } catch (Exception e) {
            Log.e(TAG, e.getMessage(), e);
            ToastExpander.showDebugMsg(context, StringUtils.getMethodName(3) + ": " + e);
        }

        return views;

    }

    private void initData() {
        try {
            if (widgetID == AppWidgetManager.INVALID_APPWIDGET_ID) return;
            final long t0 = System.currentTimeMillis();

            eventsData = ContactsEvents.getInstance();
            eventsData.initLanguage(context);
            localizedResources = eventsData.getResources();

            Bundle options = AppWidgetManager.getInstance(context).getAppWidgetOptions(widgetID);
            this.widgetWidth = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH);

            final AppWidgetProviderInfo appWidgetInfo = AppWidgetManager.getInstance(context).getAppWidgetInfo(widgetID);
            if (appWidgetInfo == null) return;
            String widgetType = appWidgetInfo.provider.getShortClassName().substring(1);
            widgetTypeCached = widgetType;

            widgetPref = eventsData.getWidgetPreference(widgetID, widgetType);

            widgetPref_eventInfo = new ArrayList<>();
            if (widgetPref.size() > 4 && !widgetPref.get(4).isEmpty()) {
                widgetPref_eventInfo = Arrays.asList(widgetPref.get(4).split(Constants.REGEX_PLUS));
            }

            widgetPref_onClick = eventsData.preferences_widgets_on_click_action;
            if (widgetPref.size() > 12 && !widgetPref.get(12).isEmpty() && !widgetPref.get(12).equals("1")) {
                try {
                    widgetPref_onClick = Integer.parseInt(widgetPref.get(12));
                } catch (NumberFormatException ignored) { /**/ }
            }

            showDividers = widgetPref_eventInfo.contains(localizedResources.getString(R.string.pref_EventInfo_Dividers_ID));

            colorWidgetBorder = ContextCompat.getColor(context, R.color.pref_Widgets_Color_WidgetBorder_default);
            if (widgetPref.size() > 5 && !widgetPref.get(5).isEmpty()) {
                try {
                    String[] prefColors = widgetPref.get(5).split(Constants.REGEX_PLUS, -1);
                    if (prefColors.length > 1 && !prefColors[1].isEmpty()) {
                        colorWidgetBorder = Color.parseColor(prefColors[1]);
                    }
                } catch (Exception ignored) { /**/ }
            }

            final String prefSignature = TextUtils.join(",", widgetPref);
            final boolean prefsChanged = !prefSignature.equals(lastPrefSignature);
            final boolean dataEmpty = eventsData.isEmptyEventList();
            final boolean dataStale = System.currentTimeMillis() - eventsData.statLastComputeDates
                    > Constants.TIME_FORCE_UPDATE + eventsData.statTimeComputeDates;
            final boolean dataChanged = eventsData.statLastComputeDates != lastDataVersion;
            final boolean needReload = prefsChanged || eventListView.isEmpty() || dataChanged;

            final long t1 = System.currentTimeMillis();
            boolean didGetEvents = false;

            if (needReload) {
                if (dataEmpty) {
                    eventsData.getEvents();
                    didGetEvents = true;
                } else if (dataStale && !prefsChanged) {
                    eventsData.getEvents();
                    didGetEvents = true;
                }

                lastDataVersion = eventsData.statLastComputeDates;
                lastPrefSignature = prefSignature;
                photoCache.clear();

                rebuildEventList();

                // getEventsAsync при смене настроек НЕ запускаем: он даёт ещё один
                // полный пуш коллекции в систему + полный ре-декод всех фото.
                // Свежесть данных обеспечивает плановый будильник обновления виджетов.
            }

            final long t2 = System.currentTimeMillis();

            // Сброс учёта и расчёт размера фото
            photoBytesAtPos.clear();
            photoUsedBytes = 0;
            viewCallCount = 0;
            cacheHit = 0;
            cacheMiss = 0;
            calcPhotoParams();

            if (eventsData.preferences_debug_on)
                Log.i(TAG, "initData ms: prefs=" + (t1 - t0) + " data=" + (t2 - t1)
                        + " total=" + (System.currentTimeMillis() - t0)
                        + " needReload=" + needReload + " getEvents=" + didGetEvents
                        + " events=" + eventsData.getEventList().size());

        } catch (Exception e) {
            Log.e(TAG, e.getMessage(), e);
            ToastExpander.showDebugMsg(context, StringUtils.getMethodName(3) + ": " + e);
        }
    }

    /** Построение eventListView по текущим widgetPref */
    private void rebuildEventList() {
        eventListView.clear();
        List<String> filteredEventList = eventsData.getFilteredEventList(eventsData.getEventList(), widgetPref);

        //Ограничения объёма
        int maxEvents = 50;
        int maxDays = 0;
        String prefScope = "";
        if (widgetPref.size() > 8) prefScope = widgetPref.get(8);

        if (StringUtils.hasContent(prefScope)) {
            Matcher matchScopes = Pattern.compile(Constants.REGEX_EVENTS_SCOPE).matcher(prefScope);
            if (matchScopes.find()) {
                // В настройке хранится "0" (= «Все») или само число.
                // Сверка со списком элементов спиннера не нужна: regex гарантирует цифры,
                // а наборы элементов у спискового и фото-виджета разные.
                final String scopeEvents = matchScopes.group(1);
                if (scopeEvents != null) {
                    try {
                        maxEvents = Math.max(0, Integer.parseInt(scopeEvents));
                    } catch (NumberFormatException ignored) { /**/ }
                }
                final String scopeDays = matchScopes.group(2);
                if (scopeDays != null) {
                    try {
                        maxDays = Math.max(0, Integer.parseInt(scopeDays));
                    } catch (NumberFormatException ignored) { /**/ }
                }
            }
        }

        if (maxEvents == 0 && maxDays == 0) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                // Лимит binder-транзакции: даже при "Все" не более 200 событий
                final int BINDER_LIMIT = 200;
                // "Все события" — ограничиваем до BINDER_LIMIT
                int count = Math.min(filteredEventList.size(), BINDER_LIMIT);
                for (int i = 0; i < count; i++) {
                    eventListView.add(filteredEventList.get(i));
                }
            } else {
                eventListView.addAll(filteredEventList);
            }
        } else {
            Date currentDay = eventsData.getToday().getTime();
            for (int i = 0, filteredEventListSize = filteredEventList.size(); i < filteredEventListSize; i++) {
                if (maxEvents > 0 && i >= maxEvents) break;
                String event = filteredEventList.get(i);
                if (maxDays > 0) {
                    String[] singleEventArray = event.split(Constants.STRING_EOT, -1);
                    Date eventDate = null;
                    try {
                        eventDate = Objects.requireNonNull(ContactsEvents.sdf_DDMMYYYY.get()).parse(singleEventArray[ContactsEvents.Position_eventDateNextTime]);
                    } catch (Exception e) { /**/ }

                    if (eventDate != null) {
                        long countDays = AppDateUtils.countDaysDiff(currentDay, eventDate);
                        if (countDays + 1 > maxDays) break;
                    }
                }
                eventListView.add(event);
            }
        }
    }

    private void calcPhotoParams() {
        boolean showPhotos = widgetPref_eventInfo.isEmpty()
                ? eventsData.preferences_widgets_event_info.contains(localizedResources.getString(R.string.pref_EventInfo_Photo_ID))
                : widgetPref_eventInfo.contains(localizedResources.getString(R.string.pref_EventInfo_Photo_ID));

        String widgetType = null;
        try {
            AppWidgetProviderInfo info = AppWidgetManager.getInstance(context).getAppWidgetInfo(widgetID);
            if (info != null) {
                widgetType = info.provider.getShortClassName().substring(1);
            }
        } catch (Exception ignored) {}

        photoParams = WidgetPhotoBudget.calcPhotoParams(
                context,
                widgetPref,
                widgetWidth,
                eventListView.size(),
                showPhotos,
                widgetType,
                widgetID,
                eventsData.preferences_debug_on
        );
    }

    @Override
    public void onCreate() {}

    @Override
    public void onDataSetChanged() { initData(); }

    @Override
    public void onDestroy() {
        // Только сброс ссылок: битмапы могут ещё использоваться отданными RemoteViews
        photoCache.clear();
        photoBytesAtPos.clear();
    }

    /** Дешёвая проверка: не устарели ли настройки виджета. Вызывается до отрисовки. */
    private void ensureFresh() {
        try {
            if (widgetID == AppWidgetManager.INVALID_APPWIDGET_ID) return;
            if (eventsData == null || widgetTypeCached == null || widgetPref == null) {
                initData();
                return;
            }
            final String sig = TextUtils.join(",", eventsData.getWidgetPreference(widgetID, widgetTypeCached));
            if (!sig.equals(lastPrefSignature)
                    || eventsData.statLastComputeDates != lastDataVersion) {
                initData();
            }
        } catch (Exception e) {
            Log.e(TAG, e.getMessage(), e);
        }
    }

    /** ensureFresh() с троттлингом: можно вызывать из getViewAt без заметных затрат */
    private void ensureFreshThrottled() {
        final long now = System.currentTimeMillis();
        if (now - lastFreshCheckMs < 500) return;
        lastFreshCheckMs = now;
        ensureFresh();
    }

    @Override
    public int getCount() {
        ensureFresh();
        return eventListView.size();
    }

    @Nullable
    @Override
    public RemoteViews getLoadingView() { return null; }

    @Override
    public int getViewTypeCount() { return 1; }

    @Override
    public long getItemId(int position) { return position; }

    @Override
    public boolean hasStableIds() { return true; }
}
