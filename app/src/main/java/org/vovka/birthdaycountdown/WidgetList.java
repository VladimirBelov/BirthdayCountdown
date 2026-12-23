/*
 * *
 *  * Created by Vladimir Belov on 23.12.2026, 14:57
 *  * Copyright (c) 2018 - 2026. All rights reserved.
 *  * Last modified 23.12.2026, 14:22
 *
 */

package org.vovka.birthdaycountdown;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.appwidget.AppWidgetProviderInfo;
import android.content.Context;
import android.content.Intent;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.util.TypedValue;
import android.view.View;
import android.widget.RemoteViews;

import androidx.annotation.ColorInt;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;

import org.vovka.birthdaycountdown.utils.AppDateUtils;
import org.vovka.birthdaycountdown.utils.DeviceTools;
import org.vovka.birthdaycountdown.utils.ImageUtils;
import org.vovka.birthdaycountdown.utils.StringUtils;
import org.vovka.birthdaycountdown.utils.WidgetPhotoBudget;

import java.text.DateFormatSymbols;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Класс WidgetList - это AppWidgetProvider, который отображает список событий в виджете.
 * <p>
 * Виджет использует RemoteViews для отображения контента и {@link WidgetListDataProvider} для заполнения списка.
 * Он поддерживает настраиваемые заголовки, цвета, границы и другие визуальные атрибуты.
 * Он использует класс {@link ContactsEvents} для обработки логики приложения, данных событий и настроек.
 */
public class WidgetList extends AppWidgetProvider {

    private static final String TAG = "WidgetList";
    final ContactsEvents eventsData = ContactsEvents.getInstance();

    private void updateAppWidget(@NonNull Context context, @NonNull AppWidgetManager appWidgetManager, int appWidgetId) {

        long statCurrentModuleStart = System.currentTimeMillis();
        final int PendingIntentImmutable = Build.VERSION.SDK_INT >= Build.VERSION_CODES.M ? PendingIntent.FLAG_IMMUTABLE : 0;
        final int PendingIntentMutable = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ? PendingIntent.FLAG_MUTABLE : 0;

        try {
            eventsData.initLanguage(context);
            Resources res = eventsData.getResources();

            final AppWidgetProviderInfo appWidgetInfo = AppWidgetManager.getInstance(eventsData.getContext()).getAppWidgetInfo(appWidgetId);
            String widgetType = Constants.WIDGET_TYPE_LIST;
            if (appWidgetInfo != null) {
                widgetType = appWidgetInfo.provider.getShortClassName().substring(1);
            }
            List<String> widgetPref = eventsData.getWidgetPreference(appWidgetId, widgetType);

            List<String> widgetPref_eventInfo = new ArrayList<>();
            if (widgetPref.size() > 4 && !widgetPref.get(4).isEmpty()) {
                widgetPref_eventInfo = Arrays.asList(widgetPref.get(4).split(Constants.REGEX_PLUS));
            }

            RemoteViews views;
            // https://stackoverflow.com/questions/9953892/how-to-put-divider-at-particular-position-in-an-android-list-view
            if (widgetPref_eventInfo.contains(res.getString(R.string.pref_EventInfo_Dividers_ID))) {
                views = new RemoteViews(eventsData.getContext().getPackageName(), R.layout.widgetlist_dividers);
            } else {
                views = new RemoteViews(eventsData.getContext().getPackageName(), R.layout.widgetlist);
            }

            //Кнопка настроек
            if (DeviceTools.isWidgetSupportConfig() && !widgetPref_eventInfo.contains(res.getString(R.string.pref_EventInfo_ButtonConfig_ID))) {
                views.setViewVisibility(R.id.config_button, View.GONE);
            } else {
                views.setViewVisibility(R.id.config_button, View.VISIBLE);
                Intent intentConfig = new Intent(context, WidgetConfigureActivity.class);
                intentConfig.setAction(Constants.ACTION_LAUNCH);
                intentConfig.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId);
                views.setOnClickPendingIntent(R.id.config_button, PendingIntent.getActivity(context, appWidgetId, intentConfig, PendingIntentImmutable));
            }
            //todo: https://stackoverflow.com/questions/5070413/widget-double-click

            List<String> filteredEventList = eventsData.getFilteredEventList(eventsData.getEventList(), widgetPref);
            int eventsToShow = filteredEventList.size();

            if (eventsData.preferences_debug_on) {
                views.setTextViewText(R.id.info, res.getString(R.string.widget_msg_updated)
                        + Objects.requireNonNull(eventsData.sdf_DDMMYYYYHHMM.get()).format(Calendar.getInstance().getTime())
                        + "\n" + res.getString(R.string.widget_msg_events) + eventsToShow + "/" + eventsData.getEventList().size());
            } else {
                views.setTextViewText(R.id.info, "");
            }

            //Заголовок виджета (с макросами)
            String prefWidgetCaption = "";
            if (widgetPref.size() > 9) {
                prefWidgetCaption = widgetPref.get(9);
                if (prefWidgetCaption.contains("##")) { // День недели
                    prefWidgetCaption = prefWidgetCaption.replace("##",
                            new DateFormatSymbols(Locale.forLanguageTag(eventsData.currentLocale))
                                    .getWeekdays()[Calendar.getInstance().get(Calendar.DAY_OF_WEEK)].toUpperCase());
                } else if (prefWidgetCaption.contains("#")) { // День недели (кратко)
                    prefWidgetCaption = prefWidgetCaption.replace("#",
                            new DateFormatSymbols(Locale.forLanguageTag(eventsData.currentLocale))
                                    .getShortWeekdays()[Calendar.getInstance().get(Calendar.DAY_OF_WEEK)].toUpperCase());
                }
                if (prefWidgetCaption.contains("@@")) { // Дата
                    String date = AppDateUtils.getDateFormatted(
                            Objects.requireNonNull(ContactsEvents.sdf_DDMMYYYY.get()).format(Calendar.getInstance().getTime()), ContactsEvents.FormatDate.WithYear,
                            eventsData.preferences_date_format, eventsData.getContext(), eventsData.getResources(), eventsData.currentLocale).toUpperCase();
                    prefWidgetCaption = prefWidgetCaption.replace("@@", date);
                } else if (prefWidgetCaption.contains("@")) { // Дата (без года)
                    String date = AppDateUtils.getDateFormatted(
                            Objects.requireNonNull(ContactsEvents.sdf_DDMMYYYY.get()).format(Calendar.getInstance().getTime()), ContactsEvents.FormatDate.WithoutYear,
                            eventsData.preferences_date_format, eventsData.getContext(), eventsData.getResources(), eventsData.currentLocale).toUpperCase();
                    prefWidgetCaption = prefWidgetCaption.replace("@", date);
                }
            }

            double defaultMagnify = 1.6;
            float sizeForWidgetElement = ImageUtils.getSizeForWidgetElement(widgetPref, 1, Constants.WIDGET_TEXT_SIZE_TINY, defaultMagnify);
            if (!prefWidgetCaption.isEmpty()) {
                views.setViewVisibility(R.id.caption, View.VISIBLE);
                views.setTextViewText(R.id.caption, prefWidgetCaption);
                views.setTextViewTextSize(R.id.caption, TypedValue.COMPLEX_UNIT_SP, sizeForWidgetElement);
                views.setTextColor(R.id.caption, eventsData.preferences_widgets_color_widget_caption);
                views.setViewPadding(R.id.caption, ImageUtils.Dip2Px(res, 10), 0, 0, 0);
            } else {
                views.setViewVisibility(R.id.caption, View.INVISIBLE);
            }
            //Отступ списка от заголовка
            if (!prefWidgetCaption.isEmpty() || eventsData.preferences_debug_on) {
                int paddingTop = (int) TypedValue.applyDimension(
                        TypedValue.COMPLEX_UNIT_DIP,
                        (float) (22 * sizeForWidgetElement / (Constants.WIDGET_TEXT_SIZE_TINY * defaultMagnify)), res.getDisplayMetrics()
                );
                views.setViewPadding(R.id.widget_layout, 0, paddingTop, 0, 0);
            } else {
                views.setViewPadding(R.id.widget_layout, 0, 0, 0, 0);
            }

            //Реакция на нажатие
            Intent listClickIntent = new Intent(context, WidgetList.class);
            listClickIntent.setAction(Constants.ACTION_CLICK);
            PendingIntent listClickPIntent = PendingIntent.getBroadcast(context, 0, listClickIntent, PendingIntentMutable);
            views.setPendingIntentTemplate(R.id.widget_list, listClickPIntent);

            //Сообщение при отсутствии событий
            String prefZeroEventsMessage = "";
            if (widgetPref.size() > 7)
                prefZeroEventsMessage = widgetPref.get(7).replace(Constants.STRING_EOT, ",");
            views.setTextViewText(R.id.empty_view, TextUtils.isEmpty(prefZeroEventsMessage) ? res.getString(R.string.msg_no_events) : prefZeroEventsMessage);

            //Цвет подложки и бордюра
            @ColorInt int colorWidgetBackground = ContextCompat.getColor(context, R.color.pref_Widgets_Color_WidgetBackground_default);
            @ColorInt int colorWidgetBorder = ContextCompat.getColor(context, R.color.pref_Widgets_Color_WidgetBorder_default);

            if (widgetPref.size() > 5 && !widgetPref.get(5).isEmpty()) {
                try {
                    String[] prefColors = widgetPref.get(5).split(Constants.REGEX_PLUS, -1);
                    if (!prefColors[0].isEmpty())
                        colorWidgetBackground = Color.parseColor(prefColors[0]);
                    if (prefColors.length > 1 && !prefColors[1].isEmpty()) {
                        colorWidgetBorder = Color.parseColor(prefColors[1]);
                    }
                } catch (Exception e) { /* */}
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                views.setInt(R.id.caption_bar, Constants.METHOD_SET_BACKGROUND_COLOR, Color.TRANSPARENT);
                views.setInt(R.id.widget_list, Constants.METHOD_SET_BACKGROUND_COLOR, Color.TRANSPARENT);
                views.setInt(R.id.widget_frame, Constants.METHOD_SET_BACKGROUND_RES, R.drawable.widget_bg_rounded);
                views.setColorStateList(R.id.widget_frame, "setBackgroundTintList", android.content.res.ColorStateList.valueOf(colorWidgetBackground));
                views.setBoolean(R.id.widget_frame, "setClipToOutline", true);
            } else {
                //Иначе не скрывается caption_bar
                views.setInt(R.id.caption_bar, Constants.METHOD_SET_BACKGROUND_COLOR,
                        !prefWidgetCaption.isEmpty() || eventsData.preferences_debug_on ? colorWidgetBackground : 0);
                views.setInt(R.id.widget_list, Constants.METHOD_SET_BACKGROUND_COLOR, colorWidgetBackground);
            }

            //Если события есть - рисуем бордюр, иначе - прозрачность
            if (eventsToShow > 0 && (widgetPref_eventInfo.isEmpty() ? eventsData.preferences_widgets_event_info.contains(res.getString(R.string.pref_EventInfo_Border_ID))
                    : widgetPref_eventInfo.contains(res.getString(R.string.pref_EventInfo_Border_ID)))) {
                views.setInt(R.id.widget_layout, Constants.METHOD_SET_BACKGROUND_RES, ImageUtils.getWidgetBorder(colorWidgetBorder, context, false));
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    views.setViewPadding(R.id.widget_frame, 1, 1, 1, 1);
                }
            } else {
                views.setInt(R.id.widget_layout, Constants.METHOD_SET_BACKGROUND_RES, 0);
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    views.setViewPadding(R.id.widget_frame, 0, 0, 0, 0);
                }
            }

            //Фото ближайшего события (hero): размер и память считаем через WidgetPhotoBudget
            views.setViewVisibility(R.id.widgetPhoto, View.GONE);
            if (widgetPref_eventInfo.contains(res.getString(R.string.pref_EventInfo_ShowNearestEventPhoto_ID)) && !filteredEventList.isEmpty()) {

                String eventInfo = filteredEventList.get(0);
                Bundle options = AppWidgetManager.getInstance(context).getAppWidgetOptions(appWidgetId);
                int widgetWidth = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH);
                final int heroSide = WidgetPhotoBudget.calcHeroSidePx(context, widgetWidth,
                        ImageUtils.getSizeForWidgetElement(widgetPref, 2, 1, 1));
                int roundingFactor = ImageUtils.getRoundingFactor(widgetPref);
                Bitmap photo = eventsData.getEventPhoto(eventInfo, true, true, false, roundingFactor);
                if (photo != null && heroSide > 0) {
                    // getEventPhoto(..., suggestSquared=true) уже вернул квадрат — масштабируем 1:1
                    Bitmap photo_small = Bitmap.createScaledBitmap(photo, heroSide, heroSide, true);
                    views.setImageViewBitmap(R.id.widgetPhoto, photo_small);
                    views.setViewVisibility(R.id.widgetPhoto, View.VISIBLE);
                    if (!prefWidgetCaption.isEmpty()) {
                        int captionPadding = heroSide
                                + (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 10f, res.getDisplayMetrics());
                        views.setViewPadding(R.id.caption, captionPadding, 0, 0, 0);
                    }
                }
            }

            //Привязка адаптера
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                WidgetListDataProvider factory = new WidgetListDataProvider(
                        context,
                        new Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                );
                factory.onDataSetChanged();
                try {
                    RemoteViews.RemoteCollectionItems.Builder builder =
                            new RemoteViews.RemoteCollectionItems.Builder()
                                    .setViewTypeCount(factory.getViewTypeCount())
                                    .setHasStableIds(factory.hasStableIds());
                    for (int i = 0; i < factory.getCount(); i++) {
                        RemoteViews item = factory.getViewAt(i);
                        if (item != null) {
                            builder.addItem(factory.getItemId(i), item);
                        }
                    }
                    views.setRemoteAdapter(R.id.widget_list, builder.build());
                } finally {
                    factory.onDestroy();
                }
            } else {
                //в Android 16 setRemoteAdapter принудительно (внутри framework) конвертируется в RemoteCollectionItems
                // https://issuetracker.google.com/issues/398066578
                // list widget it now calls ListWidgetRemoteViewsFactory#getViewAt for all items, regardless of how many are actually visible
                // https://github.com/UweTrottmann/SeriesGuide/issues/1118
                Intent adapter = new Intent(context, WidgetListService.class);
                adapter.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId);
                Uri data = Uri.parse(adapter.toUri(Intent.URI_INTENT_SCHEME));
                adapter.setData(data); //Чтобы разные виджеты одного адаптера отличались для системы
                views.setRemoteAdapter(R.id.widget_list, adapter);
            }
            views.setEmptyView(R.id.widget_list, R.id.empty_view);

            ToastExpander.showDebugMsg(context, Build.VERSION.SDK_INT < Build.VERSION_CODES.S ?
                    res.getString(R.string.msg_debug_widget_list_config, widgetType, appWidgetId,
                            res.getResourceEntryName(views.getLayoutId()), TextUtils.join(",", widgetPref))
                    : widgetType.concat(":")
                    .concat(String.valueOf(appWidgetId)).concat("\n")
                    .concat(TextUtils.join(",", widgetPref))
            );

            //Запуск обновления
            appWidgetManager.updateAppWidget(appWidgetId, views);
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                appWidgetManager.notifyAppWidgetViewDataChanged(appWidgetId, R.id.widget_list);
            }

        } catch (Exception e) {
            Log.e(TAG, e.getMessage(), e);
            ToastExpander.showDebugMsg(context, StringUtils.getMethodName(3) + ": " + e);
        } finally {
            eventsData.statTimeUpdateWidgets += System.currentTimeMillis() - statCurrentModuleStart;
            eventsData.statActiveWidgets++;
        }
    }

    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] widgetIds) {

        for (int widgetId : widgetIds) {
            updateAppWidget(context, appWidgetManager, widgetId);
        }
    }

    @Override
    public void onDeleted (Context context, int[] widgetIds) {

        for (int widgetId : widgetIds) {
            eventsData.removeWidgetPreference(widgetId);
        }

    }

    @Override
    public void onAppWidgetOptionsChanged(Context context, AppWidgetManager appWidgetManager, int appWidgetId, Bundle newOptions) {

        try {

            updateAppWidget(context, appWidgetManager, appWidgetId);
            super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions);

        } catch (Exception e) {
            Log.e(TAG, e.getMessage(), e);
            ToastExpander.showDebugMsg(context, StringUtils.getMethodName(3) + ": " + e);
        }
    }

    @Override
    public void onReceive(Context context, Intent intent) {

        super.onReceive(context, intent);

        try {
            final String action = intent.getAction();
            if (action != null && action.equalsIgnoreCase(Constants.ACTION_CLICK)) {
                String eventInfo = intent.getStringExtra(Constants.EXTRA_CLICKED_EVENT);
                int appWidgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID);
                int pref_onClick = 0;
                try {
                    pref_onClick = intent.getIntExtra(Constants.EXTRA_CLICKED_PREFS, Integer.parseInt(context.getString(R.string.pref_Widgets_OnClick_default)));
                } catch (NumberFormatException ignored) { /**/ }
                if (pref_onClick == 0 || eventInfo == null || eventInfo.isEmpty()) return;

                String[] singleEventArray = eventInfo.split(Constants.STRING_EOT, -1);
                String eventText = StringUtils.getNotNullString(intent.getStringExtra(Constants.EXTRA_CLICKED_TEXT));
                Intent intentAction = ContactsEvents.getViewActionIntent(eventInfo, eventText, singleEventArray, pref_onClick, context);
                if (intentAction != null) {
                    try {
                        intentAction.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId);
                        context.getApplicationContext().startActivity(intentAction);
                    } catch (android.content.ActivityNotFoundException e) { /**/ }
                }
            }
        } catch (Exception e) {
            Log.e(TAG, e.getMessage(), e);
            ToastExpander.showDebugMsg(context, StringUtils.getMethodName(3) + ": " + e);
        }
    }

}
