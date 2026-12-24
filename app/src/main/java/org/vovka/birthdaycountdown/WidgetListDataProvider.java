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
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.text.HtmlCompat;

import org.vovka.birthdaycountdown.utils.AppDateUtils;
import org.vovka.birthdaycountdown.utils.ImageUtils;
import org.vovka.birthdaycountdown.utils.PhotoParams;
import org.vovka.birthdaycountdown.utils.StringUtils;
import org.vovka.birthdaycountdown.utils.WidgetPhotoBudget;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * WidgetListDataProvider предоставляет данные для виджета {@link WidgetList}.
 * Он реализует интерфейс {@link RemoteViewsService.RemoteViewsFactory} для предоставления коллекции RemoteViews,
 * которые будут отображаться в ListView виджета.
 *
 * <p>Этот класс отвечает за:</p>
 * <ul>
 *     <li>Инициализацию данных на основе настроек виджета и получение данных о событиях.</li>
 *     <li>Фильтрацию и ограничение количества отображаемых событий на основе настроек пользователя.</li>
 *     <li>Создание и заполнение отдельных RemoteViews для каждого элемента в ListView.</li>
 *     <li>Обработку нажатий пользователя на элементы списка.</li>
 *     <li>Управление жизненным циклом поставщика данных.</li>
 * </ul>
 *
 * <p><b>Ключевые функции:</b></p>
 * <ul>
 *     <li><b>Инициализация данных (initData):</b> Извлекает настройки виджета, получает данные о событиях из {@link ContactsEvents}
 *     и фильтрует список событий на основе критериев, выбранных пользователем.</li>
 *     <li><b>Фильтрация и ограничение событий:</b> Применяет ограничения к количеству событий, дней и фактов, отображаемых на основе настроек виджета.</li>
 *     <li><b>Заполнение представления (getViewAt):</b> Создает и заполняет {@link RemoteViews} для каждого события, отображая детали события,
 *     форматируя даты и применяя пользовательские цвета в зависимости от близости события. Также конструирует намерения для обработки нажатий на каждый элемент списка.</li>
 * </ul>
 */
//https://developer.android.com/guide/topics/appwidgets
//https://www.androidauthority.com/create-an-android-widget-1020839/
//https://startandroid.ru/ru/uroki/vse-uroki-spiskom/212-urok-121-vidzhety-spisok.html
//https://stackoverflow.com/questions/12980025/replacing-remoteviewsfactory-on-app-widget-update
public class WidgetListDataProvider implements RemoteViewsService.RemoteViewsFactory {

    private static final String TAG = "ListDataProvider";
    private final List<String> eventListView = new ArrayList<>();
    private final Context context;
    private Resources localizedResources;
    private final int widgetID;
    private int widgetWidth;
    private List<String> widgetPref;
    private List<String> widgetPref_eventInfo = new ArrayList<>();
    private int widgetPref_onClick = 0;
    private boolean showDividers = false;
    @ColorInt
    private int colorWidgetBorder = 0;
    private int columnToExpand = 0;
    private ContactsEvents eventsData;
    /** Подсвечивать цветом события всю строку */
    private boolean colorizeEntireRow = false;
    /** Параметры фото строк (рассчитываются через WidgetPhotoBudget) */
    private PhotoParams photoParams;
    private final SparseArray<Bitmap> photoCache = new SparseArray<>();
    private final SparseIntArray photoBytesAtPos = new SparseIntArray();
    private long photoUsedBytes = 0;
    private String lastPrefSignature = "";
    private long lastDataVersion = 0;
    private String widgetTypeCached = null;
    private long lastFreshCheckMs = 0;

    public WidgetListDataProvider(Context context, Intent intent) {
        this.context = context;
        widgetID = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID);
    }

    private void initData() {
        try {
            if (widgetID == AppWidgetManager.INVALID_APPWIDGET_ID) return;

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

            if (needReload) {
                if (dataEmpty) {
                    eventsData.getEvents();
                } else if (dataStale && !prefsChanged) {
                    eventsData.getEvents();
                }
                lastDataVersion = eventsData.statLastComputeDates;
                lastPrefSignature = prefSignature;
                photoCache.clear();
                rebuildEventList();
            }

            photoBytesAtPos.clear();
            photoUsedBytes = 0;
            calcPhotoParams();
            columnToExpand = getExpandedColumnIndex(widgetPref_eventInfo);

        } catch (Exception e) {
            Log.e(TAG, e.getMessage(), e);
            ToastExpander.showDebugMsg(context, StringUtils.getMethodName(3) + ": " + e);
        }
    }

    private void rebuildEventList() {
        eventListView.clear();
        List<String> filteredEventList = eventsData.getFilteredEventList(eventsData.getEventList(), widgetPref);

        int maxEvents = 100;
        int maxDays = 0;
        int maxFacts = 0;
        String prefScope = "";
        if (widgetPref.size() > 8) prefScope = widgetPref.get(8);

        if (StringUtils.hasContent(prefScope)) {
            Matcher matchScopes = Pattern.compile(Constants.REGEX_EVENTS_SCOPE_RAND).matcher(prefScope);
            boolean found = matchScopes.find();
            if (!found) {
                matchScopes = Pattern.compile(Constants.REGEX_EVENTS_SCOPE).matcher(prefScope).reset();
                found = matchScopes.find();
            }
            if (found) {
                // В настройке хранится "0" (= «Все») или само число — парсим напрямую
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
                try {
                    final String scopeFacts = matchScopes.group(3);
                    if (scopeFacts != null) maxFacts = Integer.parseInt(scopeFacts);
                } catch (IndexOutOfBoundsException ignored) { /**/ }
            }
        }

        List<String> eventsPrefList = new ArrayList<>();
        if (widgetPref.size() > 3 && !widgetPref.get(3).isEmpty()) {
            eventsPrefList = Arrays.asList(widgetPref.get(3).split(Constants.REGEX_PLUS));
        }

        if (maxFacts > 0 && eventsPrefList.contains(localizedResources.getString(R.string.pref_EventTypes_Facts))) {
            List<String> sourcesPrefList = new ArrayList<>();
            if (widgetPref.size() > 10 && !widgetPref.get(10).isEmpty()) {
                sourcesPrefList = Arrays.asList(widgetPref.get(10).split(Constants.REGEX_PLUS));
            }
            List<String> listFacts = eventsData.getNextRandomFacts(maxFacts, new HashSet<>(sourcesPrefList));
            for (String fact : listFacts) {
                String factDecorated = eventsData.getEventEmojiForType(Constants.EventType_Fact) + " " + fact;
                eventListView.add(factDecorated);
                eventsData.saveRecentFact(factDecorated);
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
                        eventDate = Objects.requireNonNull(ContactsEvents.sdf_DDMMYYYY.get())
                                .parse(singleEventArray[ContactsEvents.Position_eventDateNextTime]);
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

        // Hero-фото ближайшего события лежит в тех же RemoteViews — резервируем под него память,
        // чтобы строки списка не съели его долю бюджета
        long reserved = 0;
        if (!eventListView.isEmpty()
                && widgetPref_eventInfo.contains(localizedResources.getString(R.string.pref_EventInfo_ShowNearestEventPhoto_ID))) {
            int heroSide = WidgetPhotoBudget.calcHeroSidePx(context, widgetWidth,
                    ImageUtils.getSizeForWidgetElement(widgetPref, 2, 1, 1));
            reserved = WidgetPhotoBudget.heroBytes(heroSide);
        }

        photoParams = WidgetPhotoBudget.calcPhotoParams(context, widgetPref, widgetWidth,
                eventListView.size(), showPhotos, widgetTypeCached, widgetID,
                eventsData.preferences_debug_on, reserved);
    }

    private int getExpandedColumnIndex(@NonNull List<String> widgetPrefEventInfo) {
        int ind = 0;
        if (!widgetPrefEventInfo.contains(localizedResources.getString(R.string.pref_EventInfo_Expander_ID))) return ind; //Если нет расширителя
        if (!widgetPrefEventInfo.contains(localizedResources.getString(R.string.pref_EventInfo_Tab_ID)) && !widgetPrefEventInfo.contains(localizedResources.getString(R.string.pref_EventInfo_Tab2_ID))) return ind; //Если нет табуляций

        int currentColumn = 1;
        for (String eventItem : widgetPref_eventInfo) {
            if (eventItem.equals(localizedResources.getString(R.string.pref_EventInfo_Tab_ID)) || eventItem.equals(localizedResources.getString(R.string.pref_EventInfo_Tab2_ID))) {
                currentColumn++;
            } else if (eventItem.equals(localizedResources.getString(R.string.pref_EventInfo_Expander_ID))) {
                return currentColumn;
            }
        }
        return ind;
    }

    @Override
    public RemoteViews getViewAt(int position) {

        //todo: добавить возможность усиленного расширения колонки
        //todo: добавить параметр для setInt "setMaxLines" чтобы делать ячейку всегда одной строкой
        ensureFreshThrottled();

        int layoutId;
        switch (columnToExpand) {
            case 1:  layoutId = R.layout.widgetlist_item_expanded1; break;
            case 2:  layoutId = R.layout.widgetlist_item_expanded2; break;
            case 3:  layoutId = R.layout.widgetlist_item_expanded3; break;
            default: layoutId = R.layout.widgetlist_item; break;
        }
        RemoteViews views = new RemoteViews(this.context.getPackageName(), layoutId);

        try {

            views.setViewVisibility(R.id.eventCaption1, View.GONE);
            views.setViewVisibility(R.id.eventCaption2, View.GONE);
            views.setViewVisibility(R.id.eventCaption3, View.GONE);

            views.setImageViewBitmap(R.id.eventPhoto, null);
            views.setViewVisibility(R.id.eventPhoto, View.GONE);

            if (eventsData == null || widgetPref == null || localizedResources == null) return views;
            if (eventListView.size() < position + 1) return views;

            //Информация о событии
            String eventInfo = eventListView.get(position);
            String[] singleEventArray = eventInfo.split(Constants.STRING_EOT, -1);
            String colorDate = String.format("%06x", (eventsData.preferences_widgets_color_event_far & 0x00ffffff));

            List<String> eventDetails = new ArrayList<>();
            if (singleEventArray.length < ContactsEvents.Position_attrAmount) {

                eventDetails.add(eventInfo);

            } else {

                //Дата события
                String eventDistance = singleEventArray[ContactsEvents.Position_eventDistance];
                int eventDistance_Days;
                try {
                    eventDistance_Days = Integer.parseInt(eventDistance);
                } catch (Exception e) {
                    eventDistance_Days = 365;
                }

                int dateColorId = 3;
                try {
                    if (eventDistance_Days == 0) { //Сегодня

                        colorDate = String.format("%06x", (eventsData.preferences_widgets_color_event_today & 0x00ffffff));
                        dateColorId = 1;

                    } else if (eventDistance_Days >= 1 && eventDistance_Days <= eventsData.preferences_widgets_days_event_soon) { //Скоро

                        colorDate = String.format("%06x", (eventsData.preferences_widgets_color_event_soon & 0x00ffffff));
                        dateColorId = 2;

                    }
                } catch (Resources.NotFoundException nfe) { /**/ }

                //Составление события
                eventDetails.addAll(getEventDetails(singleEventArray, eventInfo, views,
                        colorDate, eventDistance_Days, eventDistance, dateColorId, position));

            }

            StringBuilder eventText = new StringBuilder();
            int colNum = 0;
            float sizeForWidgetElement = ImageUtils.getSizeForWidgetElement(widgetPref, 1, Constants.WIDGET_TEXT_SIZE_TINY, 1.6);

            for (String column: eventDetails) {
                colNum++;
                String columnText;
                if (colorizeEntireRow) {
                    columnText = Constants.HTML_COLOR_START + colorDate + Constants.HTML_COLOR_MIDDLE + column + Constants.HTML_COLOR_END;
                } else {
                    columnText = column;
                }
                if (eventText.length() > 0) {
                    eventText.append(" ");
                }
                eventText.append(columnText);

                int id;
                switch (colNum) {
                    case 1: id = R.id.eventCaption1; break;
                    case 2: id = R.id.eventCaption2; break;
                    case 3: id = R.id.eventCaption3; break;
                    default: id = 0; break;
                }
                if (id == 0) break;   // не отправляем в систему действия с несуществующим id

                views.setTextViewText(id, HtmlCompat.fromHtml(columnText, HtmlCompat.FROM_HTML_MODE_LEGACY));
                views.setTextColor(id, eventsData.preferences_widgets_color_default);
                views.setTextViewTextSize(id, TypedValue.COMPLEX_UNIT_SP, sizeForWidgetElement);
                views.setViewVisibility(id, View.VISIBLE);
            }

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
            clickIntent.putExtra(Constants.EXTRA_CLICKED_TEXT, eventText.toString());
            clickIntent.putExtra(Constants.EXTRA_CLICKED_PREFS, widgetPref_onClick);
            clickIntent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetID);
            views.setOnClickFillInIntent(R.id.eventEntry, clickIntent);

        } catch (Exception e) {
            Log.e(TAG, e.getMessage(), e);
            ToastExpander.showDebugMsg(context, StringUtils.getMethodName(3) + ": " + e);
        }

        return views;

    }

    /** Возвращает детальную информацию о событии для виджета
     * @param singleEventArray Информация о событии массивом
     * @param eventInfo Информация о событии строкой
     * @param views RemoteViews события
     * @param colorDate Цвет дня
     * @param eventDistance_Days Дней до события
     * @param eventDistance Дней до события строкой
     * @param dateColorId Id цвета дня (1 - сегодня, 2 - скоро, 3 - подальше)
     * @param position номер позиции события (для кэша картинок)
     * @return Детали события
     */
    private List<String> getEventDetails(String[] singleEventArray, String eventInfo, RemoteViews views, String colorDate,
                                         int eventDistance_Days, String eventDistance, int dateColorId, int position) {

        List<String> detailsList = new ArrayList<>();
        StringBuilder eventDetails = new StringBuilder();

        try {
            final String eventSubType = singleEventArray[ContactsEvents.Position_eventSubType];
            final String eventKey = eventsData.getEventKey(singleEventArray);
            final String eventKeyWithRawId = eventsData.getEventKeyWithRawId(singleEventArray);
            final String[] eventDistanceInfo = singleEventArray[ContactsEvents.Position_eventDistanceText].split(Constants.REGEX_BAR, -1);

            for (String eventItem : widgetPref_eventInfo) {

                final boolean notEndWithBR = !eventDetails.toString().isEmpty() && !eventDetails.toString().endsWith(Constants.HTML_BR);
                final boolean notEndWithBRorBracket = notEndWithBR && !eventDetails.toString().endsWith("(");
                final boolean notEndWithSpace = notEndWithBR && !eventDetails.toString().endsWith(" ");
                boolean isBirthdayEvent = eventSubType.equals(Constants.EventType_BirthDay) || eventSubType.equals(Constants.EventType_5K);

                if (eventItem.equals(localizedResources.getString(R.string.pref_EventInfo_Photo_ID))) {

                    if (photoParams != null && photoParams.showPhotos && photoParams.sidePx > 0) {
                        Bitmap small = photoCache.get(position);
                        final boolean hit = small != null && !small.isRecycled() && small.getWidth() == photoParams.sidePx;
                        if (!hit) {
                            Bitmap photo = eventsData.getEventPhoto(eventInfo, true, true, false, photoParams.roundingFactor);
                            if (photo != null && photo.getWidth() > 0 && photo.getHeight() > 0) {
                                final int h = Math.max(1, Math.round(photoParams.sidePx * (float) photo.getHeight() / photo.getWidth()));
                                small = Bitmap.createScaledBitmap(photo, photoParams.sidePx, h, true);
                                photoCache.put(position, small);
                            }
                        }
                        if (small != null) {
                            final int bytes = small.getAllocationByteCount();
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                                final int prevBytes = photoBytesAtPos.get(position, 0);
                                if (photoUsedBytes - prevBytes + bytes <= photoParams.budgetBytes) {
                                    photoUsedBytes = photoUsedBytes - prevBytes + bytes;
                                    photoBytesAtPos.put(position, bytes);
                                    views.setImageViewBitmap(R.id.eventPhoto, small);
                                    views.setViewVisibility(R.id.eventPhoto, View.VISIBLE);
                                }
                            } else {
                                views.setImageViewBitmap(R.id.eventPhoto, small);
                                views.setViewVisibility(R.id.eventPhoto, View.VISIBLE);
                            }
                        }
                    }

                } else if (eventItem.equals(localizedResources.getString(R.string.pref_EventInfo_EventEmoji_ID))) {

                    String eventEmoji = singleEventArray[ContactsEvents.Position_eventEmoji];
                    if (StringUtils.hasContent(eventEmoji)) {
                        if (notEndWithBR) eventDetails.append(" ");
                        eventDetails.append(eventEmoji).append(" ");
                    }

                } else if (eventItem.equals(localizedResources.getString(R.string.pref_EventInfo_FavIcon_ID))) {

                    if (eventsData.checkIsFavoriteEvent(eventKey, eventKeyWithRawId, singleEventArray[ContactsEvents.Position_starred])) {
                        if (notEndWithBR) eventDetails.append(" ");
                        eventDetails.append(Constants.eventTitleFavoritePrefix);
                    }

                } else if (eventItem.equals(localizedResources.getString(R.string.pref_EventInfo_ZodiacSign_ID))) {

                    if (isBirthdayEvent) {
                        if (notEndWithBR) eventDetails.append(" ");
                        final String zodiacSign = singleEventArray[ContactsEvents.Position_zodiacSign];
                        int indexSpace = zodiacSign.indexOf(" ");
                        if (indexSpace > -1) {
                            eventDetails.append(zodiacSign.substring(0, indexSpace)).append(" ");
                        } else {
                            eventDetails.append(zodiacSign).append(" ");
                        }
                    }

                } else if (eventItem.equals(localizedResources.getString(R.string.pref_EventInfo_ZodiacYear_ID))) {

                    if (isBirthdayEvent) {
                        if (notEndWithBR) eventDetails.append(" ");
                        final String zodiacYear = singleEventArray[ContactsEvents.Position_zodiacYear];
                        int indexSpace = zodiacYear.indexOf(" ");
                        if (indexSpace > -1) {
                            eventDetails.append(zodiacYear.substring(0, indexSpace)).append(" ");
                        } else {
                            eventDetails.append(zodiacYear).append(" ");
                        }
                    }

                } else if (eventItem.equals(localizedResources.getString(R.string.pref_EventInfo_EventCaption_ID))) {

                    if (StringUtils.hasContent(singleEventArray[ContactsEvents.Position_eventCaption])) {
                        if (notEndWithBR) eventDetails.append(" ");
                        eventDetails.append(singleEventArray[ContactsEvents.Position_eventCaption]);
                    }

                } else if (eventItem.equals(localizedResources.getString(R.string.pref_EventInfo_EventDate_Original_ID))) {

                    final String eventDay = AppDateUtils.getDateFormatted(singleEventArray[ContactsEvents.Position_eventDateFirstTime],
                            ContactsEvents.FormatDate.WithoutYear, eventsData.preferences_date_format, eventsData.getContext(),
                            eventsData.getResources(), eventsData.currentLocale);
                    if (StringUtils.hasContent(eventDay)) {
                        if (notEndWithBR) eventDetails.append(" ");
                        eventDetails.append(Constants.HTML_COLOR_START).append(colorDate).append(Constants.HTML_COLOR_MIDDLE).append(eventDay).append(Constants.HTML_COLOR_END);
                    }

                } else if (eventItem.equals(localizedResources.getString(R.string.pref_EventInfo_EventDate_Original_WithYear_ID))) {

                    final String eventDay = AppDateUtils.getDateFormatted(singleEventArray[ContactsEvents.Position_eventDateFirstTime],
                            ContactsEvents.FormatDate.WithYear, eventsData.preferences_date_format, eventsData.getContext(),
                            eventsData.getResources(), eventsData.currentLocale);
                    if (StringUtils.hasContent(eventDay)) {
                        if (notEndWithBR) eventDetails.append(" ");
                        eventDetails.append(Constants.HTML_COLOR_START).append(colorDate).append(Constants.HTML_COLOR_MIDDLE).append(eventDay).append(Constants.HTML_COLOR_END);
                    }

                } else if (eventItem.equals(localizedResources.getString(R.string.pref_EventInfo_EventDate_ID))) {

                    final String eventDay = AppDateUtils.getDateFormatted(singleEventArray[ContactsEvents.Position_eventDateNextTime],
                            ContactsEvents.FormatDate.WithoutYear, eventsData.preferences_date_format, eventsData.getContext(),
                            eventsData.getResources(), eventsData.currentLocale);
                    if (StringUtils.hasContent(eventDay)) {
                        if (notEndWithBR) eventDetails.append(" ");
                        eventDetails.append(Constants.HTML_COLOR_START).append(colorDate).append(Constants.HTML_COLOR_MIDDLE).append(eventDay).append(Constants.HTML_COLOR_END);
                    }

                } else if (eventItem.equals(localizedResources.getString(R.string.pref_EventInfo_EventDate_WithYear_ID))) {

                    final String eventDay = AppDateUtils.getDateFormatted(singleEventArray[ContactsEvents.Position_eventDateNextTime],
                            ContactsEvents.FormatDate.WithYear, eventsData.preferences_date_format, eventsData.getContext(),
                            eventsData.getResources(), eventsData.currentLocale);
                    if (StringUtils.hasContent(eventDay)) {
                        if (notEndWithBR) eventDetails.append(" ");
                        eventDetails.append(Constants.HTML_COLOR_START).append(colorDate).append(Constants.HTML_COLOR_MIDDLE).append(eventDay).append(Constants.HTML_COLOR_END);
                    }

                } else if (eventItem.equals(localizedResources.getString(R.string.pref_EventInfo_DaysBeforeEventShort_ID))) {

                    if (notEndWithBR) eventDetails.append(" ");
                    if (eventDistance_Days < 2) {
                        eventDetails.append(eventDistanceInfo[0]);
                    } else {
                        eventDetails.append(eventDistance).append(localizedResources.getString(R.string.msg_after_day_prefix_short));
                    }

                } else if (eventItem.equals(localizedResources.getString(R.string.pref_EventInfo_EventTitle_ID))) {

                    String fullName = StringUtils.getFullName(singleEventArray, eventsData.preferences_name_format);
                    if (StringUtils.hasContent(fullName)) {
                        if (notEndWithBR) eventDetails.append(" ");
                        eventDetails.append(fullName);
                    }

                } else if (eventItem.equals(localizedResources.getString(R.string.pref_EventInfo_Age_ID))) {

                    if (StringUtils.hasContent(singleEventArray[ContactsEvents.Position_age_caption])) {
                        if (notEndWithBRorBracket)
                            eventDetails.append(": ");
                        eventDetails.append(singleEventArray[ContactsEvents.Position_age_caption]);
                    }

                } else if (eventItem.equals(localizedResources.getString(R.string.pref_EventInfo_EventLabel_ID))) {

                    String eventLabel = singleEventArray[ContactsEvents.Position_eventLabel];
                    if (!StringUtils.hasContent(eventLabel) && !widgetPref_eventInfo.contains(localizedResources.getString(R.string.pref_EventInfo_EventCaption_ID))) {
                        eventLabel = singleEventArray[ContactsEvents.Position_eventCaption];
                    }

                    if (StringUtils.hasContent(eventLabel)) {
                        if (notEndWithBR) eventDetails.append(" ");
                        eventDetails.append(eventLabel);
                    }

                } else if (eventItem.equals(localizedResources.getString(R.string.pref_EventInfo_AgeShort_ID))) {

                    String age = singleEventArray[ContactsEvents.Position_age].trim();
                    if (!age.isEmpty() && !"-1".equals(age)) {
                        if (notEndWithBRorBracket && notEndWithSpace)
                            eventDetails.append(": ");
                        eventDetails.append(singleEventArray[ContactsEvents.Position_age]);
                    }

                } else if (eventItem.equals(localizedResources.getString(R.string.pref_EventInfo_WeddingName_ID))) {

                    if (eventSubType.equals(Constants.EventType_Anniversary)) {
                        int ind1 = singleEventArray[ContactsEvents.Position_eventCaption].indexOf(" (");
                        if (ind1 > -1) {
                            if (notEndWithBR) eventDetails.append(" ");
                            eventDetails.append(singleEventArray[ContactsEvents.Position_eventCaption].substring(ind1));
                        }
                    }

                } else if (dateColorId > 2 && eventItem.equals(localizedResources.getString(R.string.pref_EventInfo_DaysBeforeEventFar_ID))) {

                    if (notEndWithBR) eventDetails.append(" ");
                    eventDetails.append(Constants.HTML_COLOR_START).append(colorDate).append(Constants.HTML_COLOR_MIDDLE)
                            .append(eventDistanceInfo[0]).append(Constants.HTML_COLOR_END);

                } else if (eventItem.equals(localizedResources.getString(R.string.pref_EventInfo_DaysBeforeEvent_ID))) {

                    if (notEndWithBR) eventDetails.append(" ");
                    eventDetails.append(Constants.HTML_COLOR_START).append(colorDate).append(Constants.HTML_COLOR_MIDDLE)
                            .append(eventDistanceInfo[0]).append(Constants.HTML_COLOR_END);

                } else if (dateColorId > 2 && eventItem.equals(localizedResources.getString(R.string.pref_EventInfo_EventDayOfWeekFar_ID))) {

                    if (eventDistanceInfo.length >= 1) {
                        if (notEndWithBR) eventDetails.append(" ");
                        eventDetails.append(eventDistanceInfo[1]);
                    }

                } else if (eventItem.equals(localizedResources.getString(R.string.pref_EventInfo_EventDayOfWeek_ID))) {

                    if (eventDistanceInfo.length >= 1) {
                        if (notEndWithBR) eventDetails.append(" ");
                        eventDetails.append(eventDistanceInfo[1]);
                    }

                } else if (eventItem.equals(localizedResources.getString(R.string.pref_EventInfo_EventDayOfWeekShort_ID))) {

                    if (eventDistanceInfo.length >= 3) {
                        if (notEndWithBR) eventDetails.append(" ");
                        eventDetails.append(eventDistanceInfo[3]);
                    }

                } else if (eventItem.equals(localizedResources.getString(R.string.pref_EventInfo_SourceIcon_ID))) {

                    String[] dates = singleEventArray[ContactsEvents.Position_dates].split(Constants.STRING_2TILDA, -1);
                    if (dates.length > 0) {
                        if (notEndWithBR) eventDetails.append(" ");
                        eventDetails.append(eventsData.getEventSourceIcon(singleEventArray));
                    }

                } else if (eventItem.equals(localizedResources.getString(R.string.pref_EventInfo_LinkIcon_ID))) {

                    if (StringUtils.hasContent(singleEventArray[ContactsEvents.Position_eventURL])) {
                        if (notEndWithBR) eventDetails.append(" ");
                        eventDetails.append("🔗");
                    }

                } else if (eventItem.equals(localizedResources.getString(R.string.pref_EventInfo_NewLine1_ID)) || eventItem.equals(localizedResources.getString(R.string.pref_EventInfo_NewLine2_ID)) || eventItem.equals(localizedResources.getString(R.string.pref_EventInfo_NewLine3_ID))) {

                    eventDetails.append(Constants.HTML_BR);

                } else if (eventItem.equals(localizedResources.getString(R.string.pref_EventInfo_CurrentAge_ID)) && !singleEventArray[ContactsEvents.Position_eventDistance].equals("0")) {

                    final String currentAge = singleEventArray[ContactsEvents.Position_age_current];
                    if (StringUtils.hasContent(currentAge)) {
                        if (notEndWithBR) eventDetails.append(" ");
                        int ind = currentAge.indexOf(" (");
                        eventDetails.append(ind != -1 ? currentAge.substring(0, ind) : currentAge);
                    }

                } else if (eventItem.equals(localizedResources.getString(R.string.pref_EventInfo_LeftBracket_ID)) || eventItem.equals(localizedResources.getString(R.string.pref_EventInfo_LeftBracket2_ID))) {

                    if (notEndWithBR) eventDetails.append(" ");
                    eventDetails.append("(");

                } else if (eventItem.equals(localizedResources.getString(R.string.pref_EventInfo_RightBracket_ID)) || eventItem.equals(localizedResources.getString(R.string.pref_EventInfo_RightBracket2_ID))) {

                    if (eventDetails.toString().endsWith("(")) {
                        eventDetails.setLength(eventDetails.length() - "(".length());
                    } else {
                        eventDetails.append(")");
                    }

                } else if (eventItem.equals(localizedResources.getString(R.string.pref_EventInfo_ColorizeEntireRow_ID))) {

                    colorizeEntireRow = true;

                } else if (eventItem.equals(localizedResources.getString(R.string.pref_EventInfo_BoldStart_ID))) {

                    eventDetails.append(Constants.HTML_BOLD_START);

                } else if (eventItem.equals(localizedResources.getString(R.string.pref_EventInfo_BoldEnd_ID))) {

                    eventDetails.append(Constants.HTML_BOLD_END);

                } else if (eventItem.equals(localizedResources.getString(R.string.pref_EventInfo_Tab_ID)) || eventItem.equals(localizedResources.getString(R.string.pref_EventInfo_Tab2_ID))) {

                    detailsList.add(eventDetails.toString());
                    eventDetails.setLength(0);

                } else if (eventItem.equals(localizedResources.getString(R.string.pref_EventInfo_Colon_ID))) {

                    eventDetails.append(": ");

                }
            }

            int len = eventDetails.length();
            int brLen = Constants.HTML_BR.length();
            if (len >= brLen && eventDetails.substring(len - brLen).equals(Constants.HTML_BR)) {
                eventDetails.setLength(len - brLen);
            }

        } catch (Exception e) {
            Log.e(TAG, e.getMessage(), e);
            ToastExpander.showDebugMsg(context, StringUtils.getMethodName(3) + ": " + e);
        }
        detailsList.add(eventDetails.toString());
        return detailsList;
    }

    @Override
    public void onCreate() {}

    @Override
    public void onDataSetChanged() { initData(); }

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

    @Override
    public void onDestroy() {
        // Только сброс ссылок: битмапы могут ещё использоваться отданными RemoteViews
        photoCache.clear();
        photoBytesAtPos.clear();
    }

    @Nullable
    @Override
    public RemoteViews getLoadingView() { return null; }

    @Override
    public int getViewTypeCount() {
        return 4;  // widgetlist_item + 3 expanded
    }

    @Override
    public long getItemId(int position) {
        // id зависит от макета: при переключении расширителя хост
        // не может переиспользовать строки старого макета
        return position * 10L + columnToExpand;
    }

    @Override
    public boolean hasStableIds() { return true; }

}
