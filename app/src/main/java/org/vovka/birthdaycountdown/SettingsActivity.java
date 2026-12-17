/*
 * *
 *  * Created by Vladimir Belov on 17.12.2026, 18:19
 *  * Copyright (c) 2018 - 2026. All rights reserved.
 *  * Last modified 17.12.2026, 14:13
 *
 */

package org.vovka.birthdaycountdown;

import android.Manifest;
import android.accounts.Account;
import android.accounts.AccountManager;
import android.accounts.AuthenticatorDescription;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.Dialog;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.content.ActivityNotFoundException;
import android.content.ClipDescription;
import android.content.ComponentName;
import android.content.ContentResolver;
import android.content.ContentUris;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.content.res.TypedArray;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.InsetDrawable;
import android.media.AudioAttributes;
import android.media.Ringtone;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.preference.MultiSelectListPreference;
import android.preference.Preference;
import android.preference.PreferenceCategory;
import android.preference.PreferenceGroup;
import android.preference.PreferenceManager;
import android.preference.PreferenceScreen;
import android.provider.CalendarContract;
import android.provider.ContactsContract;
import android.provider.MediaStore;
import android.provider.OpenableColumns;
import android.provider.Settings;
import android.text.InputType;
import android.text.Spannable;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.format.DateFormat;
import android.text.style.ForegroundColorSpan;
import android.text.style.ImageSpan;
import android.text.style.StyleSpan;
import android.util.DisplayMetrics;
import android.util.Log;
import android.util.SparseBooleanArray;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewStub;
import android.view.Window;
import android.view.WindowManager;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.CheckedTextView;
import android.widget.EditText;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListAdapter;
import android.widget.ListView;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.TimePicker;

import androidx.annotation.AnyRes;
import androidx.annotation.ArrayRes;
import androidx.annotation.ColorInt;
import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.content.res.AppCompatResources;
import androidx.appcompat.view.ContextThemeWrapper;
import androidx.appcompat.widget.Toolbar;
import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.core.graphics.Insets;
import androidx.core.text.HtmlCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import org.vovka.birthdaycountdown.utils.AppDateUtils;
import org.vovka.birthdaycountdown.utils.DeviceTools;
import org.vovka.birthdaycountdown.utils.ImageUtils;
import org.vovka.birthdaycountdown.utils.StringUtils;
import org.vovka.birthdaycountdown.utils.UiTools;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.Set;
import java.util.SortedSet;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * SettingsActivity - активность для отображения основных настроек приложения.
 */
public class SettingsActivity extends AppCompatPreferenceActivity implements SharedPreferences.OnSharedPreferenceChangeListener {
    //https://stackoverflow.com/questions/26564400/creating-a-preference-screen-with-support-v21-toolbar

    private static final String TAG = "SettingsActivity";
    private String testChannelId = "";
    private TypedArray ta = null;
    private static DisplayMetrics displayMetrics;
    private ContactsEvents eventsData;
    private String eventTypeForSelect;
    private Set<String> filesList;
    private int runningQueue = 0;
    boolean skipSharedPreferenceChangedEvent = false;
    private Insets statusBarInsets;
    private CustomTextPreference prefEnabledFeatures;
    private String localeAtCreate = "";
    private String eventTypeForIconPick;
    private Drawable backIcon;

    @Override
    public void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);
        try {

            eventsData = ContactsEvents.getInstance();
            eventsData.initLanguage(this);
            localeAtCreate = eventsData.currentLocale;

            this.setTheme(eventsData.preferences_theme.themeMain);
            this.getTheme().applyStyle(R.style.OptOutEdgeToEdgeEnforcement, false);

            setDisplayMetrics(this.getResources().getDisplayMetrics());
            setContentView(R.layout.activity_settings);

            // https://developer.android.com/about/versions/15/behavior-changes-15#window-insets says that
            // "This API is deprecated but continues to affect 3-button navigation."

            //Цвет панели навигации
            ta = this.getTheme().obtainStyledAttributes(R.styleable.Theme);
            int barColor = ta.getColor(R.styleable.Theme_windowStatusbarColor, 0);
            // Проверяем: если версия < 35 ИЛИ включена навигация кнопками
            boolean useLegacyColors = !DeviceTools.isEdgeToEdge() || DeviceTools.isButtonNavigation(this);
            // Определяем, является ли цвет слишком светлым (близким к белому)
            boolean isLightColor = (Color.red(barColor) > 200 && Color.green(barColor) > 200 && Color.blue(barColor) > 200);
            Window w = getWindow();

            // Установка цвета фона панелей
            if (useLegacyColors) {
                // Для Android < 35 или при 3-кнопочной навигации используем классический метод.
                // На Android 5.x (API < 23) иконки всегда белые, поэтому для светлого фона принудительно ставим чёрный
                int finalBarColor = (Build.VERSION.SDK_INT < Build.VERSION_CODES.M && isLightColor)
                        ? ContextCompat.getColor(this, R.color.black)
                        : barColor;
                //noinspection deprecation
                w.setStatusBarColor(finalBarColor);
                //noinspection deprecation
                w.setNavigationBarColor(finalBarColor);
            }

            // Установка цвета иконок
            // Если статус-бар светлый (белый или близкий к белому) — делаем иконки тёмными
            if (isLightColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    WindowInsetsControllerCompat controller = ViewCompat.getWindowInsetsController(w.getDecorView());
                    if (controller != null) {
                        controller.setAppearanceLightStatusBars(true);
                        controller.setAppearanceLightNavigationBars(true);
                    }
                } else {
                    w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
                }
            }

            //Цвет CutoutAppearance на повёрнутом экране
            w.setBackgroundDrawable(new ColorDrawable(ta.getColor(R.styleable.Theme_colorPrimary, ContextCompat.getColor(this, R.color.white))));

            if (DeviceTools.isEdgeToEdge()) {
                View layoutCoordinator = findViewById(R.id.coordinator);
                ViewCompat.setOnApplyWindowInsetsListener(layoutCoordinator, (v, windowInsets) -> {
                    Insets insets = windowInsets.getInsets(WindowInsetsCompat.Type.systemGestures());
                    this.statusBarInsets = insets;
                    layoutCoordinator.setPadding(0, insets.top, 0, insets.bottom);
                    return WindowInsetsCompat.CONSUMED;
                });
            }

            Toolbar toolbar = findViewById(R.id.toolbar);
            toolbar.setPopupTheme(eventsData.preferences_theme.themePopup);
            toolbar.setTitleTextColor(ta.getColor(R.styleable.Theme_windowTitleTextColor, ContextCompat.getColor(this, R.color.white)));
            setSupportActionBar(toolbar);

            backIcon = AppCompatResources.getDrawable(this, R.drawable.abc_ic_ab_back);
            if (backIcon != null) {
                backIcon = backIcon.mutate();
                int iconColor = ta.getColor(R.styleable.Theme_windowTitleTextColor,
                        ContextCompat.getColor(this, R.color.white));
                backIcon.setTint(iconColor);
            }

            ActionBar bar = getSupportActionBar();
            if (bar != null) {
                bar.setHomeButtonEnabled(true);
                bar.setDisplayHomeAsUpEnabled(true);
                bar.setDisplayShowTitleEnabled(true);
                bar.setHomeAsUpIndicator(backIcon);
                bar.setTitle(R.string.window_settings);
            }

            if (eventsData.preferences_menustyle_compact) {
                addPreferencesFromResource(R.xml.settings_compact);
            } else {
                addPreferencesFromResource(R.xml.settings);
            }
            getPreferenceScreen().getSharedPreferences().registerOnSharedPreferenceChangeListener(this);

            prefEnabledFeatures = (CustomTextPreference) findPreference(getString(R.string.pref_EnabledFeatures_key));
            if (prefEnabledFeatures != null) {
                prefEnabledFeatures.setValueProvider(() -> {
                    int countAll = 0;
                    int countEnabled = 0;
                    for (ContactsEvents.EnabledFeatures feature: ContactsEvents.EnabledFeatures.values()) {
                        countAll++;
                        if (eventsData.isFeatureEnabled(feature.getCode())) countEnabled++;
                    }
                    return countEnabled + "/" + countAll;
                });

                prefEnabledFeatures.setOnPreferenceClickListener(preference -> {
                    selectEnabledFeatures(() -> {
                        Intent intent = getIntent();
                        finish();
                        startActivity(intent);
                    });
                    return true;
                });
            }

            Preference notificationSoundPref = findPreference(getString(R.string.pref_Notifications_Ringtone_key));
            if (notificationSoundPref != null && Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                notificationSoundPref.setOnPreferenceChangeListener((preference, newValue) -> {
                    eventsData.getPreferences();
                    //todo: проверить для 13+
                    if ((eventsData.preferences_notifications_ringtone.contains(Constants.PATH_MEDIA_EXTERNAL) || eventsData.preferences_notifications2_ringtone.contains(Constants.PATH_MEDIA_EXTERNAL)) &&
                            DeviceTools.checkNoStorageAccess(this)) {

                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && shouldShowRequestPermissionRationale(Manifest.permission.READ_EXTERNAL_STORAGE)) {

                            AlertDialog.Builder builder = new AlertDialog.Builder(new ContextThemeWrapper(this, ContactsEvents.getInstance().preferences_theme.themeDialog));
                            builder.setTitle(getString(R.string.msg_no_access_storage));
                            builder.setIcon(android.R.drawable.ic_menu_info_details);
                            builder.setMessage(getString(R.string.msg_no_access_storage_hint));
                            builder.setPositiveButton(R.string.button_ok, (dialog, which) -> dialog.cancel());
                            builder.setNeutralButton(R.string.button_open_app_settings, (dialog, which) -> {
                                try {
                                    startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse(Constants.URI_PACKAGE + this.getPackageName())));
                                } catch (android.content.ActivityNotFoundException e) { /**/ }
                            });
                            AlertDialog alertToShow = builder.create();
                            alertToShow.setOnShowListener(arg0 -> {
                                alertToShow.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(ta.getColor(R.styleable.Theme_dialogButtonColor, 0));
                                alertToShow.getButton(AlertDialog.BUTTON_NEUTRAL).setTextColor(ta.getColor(R.styleable.Theme_dialogButtonColor, 0));
                            });
                            alertToShow.requestWindowFeature(Window.FEATURE_NO_TITLE);
                            alertToShow.show();

                        } else {

                            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.READ_EXTERNAL_STORAGE}, Constants.MY_PERMISSIONS_REQUEST_READ_EXTERNAL_STORAGE);

                        }

                    }
                    return true;
                });
            }


        } catch (Exception e) {
            Log.e(TAG, e.getMessage(), e);
            ToastExpander.showDebugMsg(this, StringUtils.getMethodName(3) + ": " + e);
            showPreferences();
        }

    }

    @Override
    protected void onResume() {
        super.onResume();

        if (getPreferenceScreen() != null && getPreferenceScreen().getSharedPreferences() != null) {
            getPreferenceScreen().getSharedPreferences().registerOnSharedPreferenceChangeListener(this);

            ContactsEvents eventsData = ContactsEvents.getInstance();
            eventsData.initLanguage(this);

            if (!localeAtCreate.equals(eventsData.currentLocale)) {
                recreate();
                return;
            }

            if (eventsData.isEmptyEventList() || System.currentTimeMillis() - eventsData.statLastComputeDates > Constants.TIME_FORCE_UPDATE + eventsData.statTimeComputeDates) {
                eventsData.getEventsAsync(null);
            }

            if (prefEnabledFeatures != null) {
                prefEnabledFeatures.refresh();
            }
            updateTitles();
            updateVisibility();
            setSummaryUpdate();
            setupEventTypeActions();
        }
    }

    @Override
    protected void onRestoreInstanceState(Bundle savedInstanceState) {
        try {
            super.onRestoreInstanceState(savedInstanceState);
        } catch (android.os.BadParcelableException e) {
            Log.e(TAG, "Failed to restore preference dialog state", e);

            // Очищаем проблемный Bundle, чтобы не пытаться восстановить его снова
            if (savedInstanceState != null) {
                savedInstanceState.clear();
            }
            // Диалог предпочтений просто не восстановится — пользователь откроет его заново
        } catch (Exception e) {
            // Любые другие ошибки — логируем и пробрасываем, чтобы не маскировать реальные баги
            Log.e(TAG, "Unexpected error in onRestoreInstanceState", e);
            throw e;
        }
    }

    @Override
    protected void onDestroy() {
        if (ta != null) ta.recycle();
        super.onDestroy();
    }

    @Override
    public void onBackPressed() {
        if (isTaskRoot()) {
            Intent intent = new Intent();
            intent.setComponent(eventsData.getActiveMainComponent());
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        } else {
            super.onBackPressed();
        }
    }

    /**
     * Обновление заголовка пользовательских событий и summary
     */
    private void updateTitles() {
        try {
            PreferenceCategory prefCat;

            // Типы событий
            MultiSelectListPreference pref = (MultiSelectListPreference) findPreference(getString(R.string.pref_List_Events_key));
            if (pref != null) {
                pref.setEntries(eventsData.getEventTypesWithEmoji().toArray(new CharSequence[0]));
            }
            pref = (MultiSelectListPreference) findPreference(getString(R.string.pref_Notifications_Events_key));
            if (pref != null) {
                pref.setEntries(eventsData.getEventTypesWithEmojiForNotify().toArray(new CharSequence[0]));
            }
            pref = (MultiSelectListPreference) findPreference(getString(R.string.pref_Notifications2_Events_key));
            if (pref != null) {
                pref.setEntries(eventsData.getEventTypesWithEmojiForNotify().toArray(new CharSequence[0]));
            }

            // Факты
            prefCat = (PreferenceCategory) findPreference(getString(R.string.pref_CustomEvents_Fact_key));
            if (!eventsData.preferences_fact_caption.isEmpty()) {
                prefCat.setTitle(eventsData.preferences_fact_caption);
            }

            // Custom1
            prefCat = (PreferenceCategory) findPreference(getString(R.string.pref_CustomEvents_Custom1_key));
            if (!eventsData.preferences_customevent1_caption.isEmpty()) {
                prefCat.setTitle(eventsData.preferences_customevent1_caption);
                prefCat.setSummary(null); // Убираем summary если заголовок заполнен
            } else {
                prefCat.setTitle(getString(R.string.pref_CustomEvents_Custom_title));
                prefCat.setSummary(getString(R.string.pref_CustomEvents_Custom_Caption_summary)); // Показываем подсказку
            }

            // Custom2
            prefCat = (PreferenceCategory) findPreference(getString(R.string.pref_CustomEvents_Custom2_key));
            if (!eventsData.preferences_customevent2_caption.isEmpty()) {
                prefCat.setTitle(eventsData.preferences_customevent2_caption);
                prefCat.setSummary(null);
            } else {
                prefCat.setTitle(getString(R.string.pref_CustomEvents_Custom_title));
                prefCat.setSummary(getString(R.string.pref_CustomEvents_Custom_Caption_summary));
            }

            // Custom3
            prefCat = (PreferenceCategory) findPreference(getString(R.string.pref_CustomEvents_Custom3_key));
            if (!eventsData.preferences_customevent3_caption.isEmpty()) {
                prefCat.setTitle(eventsData.preferences_customevent3_caption);
                prefCat.setSummary(null);
            } else {
                prefCat.setTitle(getString(R.string.pref_CustomEvents_Custom_title));
                prefCat.setSummary(getString(R.string.pref_CustomEvents_Custom_Caption_summary));
            }

            // Custom4
            prefCat = (PreferenceCategory) findPreference(getString(R.string.pref_CustomEvents_Custom4_key));
            if (!eventsData.preferences_customevent4_caption.isEmpty()) {
                prefCat.setTitle(eventsData.preferences_customevent4_caption);
                prefCat.setSummary(null);
            } else {
                prefCat.setTitle(getString(R.string.pref_CustomEvents_Custom_title));
                prefCat.setSummary(getString(R.string.pref_CustomEvents_Custom_Caption_summary));
            }

            // Custom5
            prefCat = (PreferenceCategory) findPreference(getString(R.string.pref_CustomEvents_Custom5_key));
            if (!eventsData.preferences_customevent5_caption.isEmpty()) {
                prefCat.setTitle(eventsData.preferences_customevent5_caption);
                prefCat.setSummary(null);
            } else {
                prefCat.setTitle(getString(R.string.pref_CustomEvents_Custom_title));
                prefCat.setSummary(getString(R.string.pref_CustomEvents_Custom_Caption_summary));
            }

        } catch (Exception e) {
            Log.e(TAG, e.getMessage(), e);
            ToastExpander.showDebugMsg(this, StringUtils.getMethodName(3) + ": " + e);
        }
    }

    private void updateVisibility() {

        try {

            this.setTheme(eventsData.preferences_theme.themeMain);

            final boolean pref_menu_isCompact = eventsData.preferences_menustyle_compact;
            final boolean disabledSelectSources = !eventsData.isFeatureEnabled(Constants.FEATURE_SELECT_SOURCES);
            final boolean disabledMoreSettings = !eventsData.isFeatureEnabled(Constants.FEATURE_MORE_SETTINGS);
            final boolean disabledMoreNotifySettings = !eventsData.isFeatureEnabled(Constants.FEATURE_NOTIFY_MORE_SETTINGS);
            final boolean disabledMoreWidgetsSettings = !eventsData.isFeatureEnabled(Constants.FEATURE_WIDGETS_MORE_SETTINGS);
            final boolean enabledNotifyQ2 = eventsData.isFeatureEnabled(Constants.FEATURE_NOTIFY_Q2);
            final boolean disabledTools = !eventsData.isFeatureEnabled(Constants.FEATURE_TOOLS);
            final boolean enabledEditLayout = eventsData.isFeatureEnabled(Constants.FEATURE_EDIT_LAYOUT);

            hidePreference(disabledMoreSettings, R.string.pref_Common_key, R.string.pref_Icon_key);
            hidePreference(disabledMoreSettings, R.string.pref_Common_key, R.string.pref_List_DateFormat_key);
            hidePreference(disabledMoreSettings, R.string.pref_Common_key, R.string.pref_List_AgeFormat_key);
            hidePreference(disabledMoreSettings, R.string.pref_Common_key, R.string.pref_Female_Names_key);
            hidePreference(disabledMoreSettings, R.string.pref_Common_key, R.string.pref_Male_Names_key);
            hidePreference(disabledMoreSettings, R.string.pref_Common_key, R.string.pref_List_NameFormat_key);
            hidePreference(disabledMoreSettings, R.string.pref_Common_key, R.string.pref_LocalEvents_PhotoSize_key);

            hidePreference(disabledMoreSettings, R.string.pref_CustomEvents_key, R.string.pref_CustomEvents_Rules_key);
            hidePreference(disabledMoreSettings, R.string.pref_CustomEvents_Birthday_key, R.string.pref_CustomEvents_Birthday_Calendars_UseYear_key);
            hidePreference(disabledMoreSettings, R.string.pref_CustomEvents_Other_key, R.string.pref_CustomEvents_Other_Calendars_UseYear_key);
            hidePreference(disabledMoreSettings, R.string.pref_CustomEvents_Custom1_key, R.string.pref_CustomEvents_Custom1_UseYear_key);
            hidePreference(disabledMoreSettings, R.string.pref_CustomEvents_Custom2_key, R.string.pref_CustomEvents_Custom2_UseYear_key);
            hidePreference(disabledMoreSettings, R.string.pref_CustomEvents_Custom3_key, R.string.pref_CustomEvents_Custom3_UseYear_key);
            hidePreference(disabledMoreSettings, R.string.pref_CustomEvents_Custom4_key, R.string.pref_CustomEvents_Custom4_UseYear_key);
            hidePreference(disabledMoreSettings, R.string.pref_CustomEvents_Custom5_key, R.string.pref_CustomEvents_Custom5_UseYear_key);

            hidePreference(disabledSelectSources, R.string.pref_EventList_key, R.string.pref_List_EventSources_key);
            hidePreference(enabledEditLayout, R.string.pref_EventList_key, R.string.pref_List_EventInfo_key);
            hidePreference(!enabledEditLayout, R.string.pref_EventList_key, R.string.pref_List_EventInfo_Config_key);
            hidePreference(disabledMoreSettings, R.string.pref_EventList_key, R.string.pref_List_CustomCaption_key);
            hidePreference(disabledMoreSettings, R.string.pref_EventList_key, R.string.pref_List_CustomTodayEventCaption_key);
            hidePreference(disabledMoreSettings, R.string.pref_EventList_key, R.string.pref_List_OnClick_key);
            hidePreference(disabledMoreSettings, R.string.pref_EventList_key, R.string.pref_List_FastScroll_key);
            hidePreference(disabledMoreSettings, R.string.pref_EventList_key, R.string.pref_List_QuickAction_key);
            hidePreference(disabledMoreSettings, R.string.pref_EventList_key, R.string.pref_List_Margin_key);
            hidePreference(disabledMoreSettings, R.string.pref_EventList_key, R.string.pref_List_Jubilee_Algorithm_key);
            hidePreference(disabledMoreSettings, R.string.pref_EventList_key, R.string.pref_List_SearchDepth_key);
            hidePreference(disabledMoreSettings, R.string.pref_EventList_key, R.string.pref_List_TopPadding_key);

            hidePreference(disabledMoreWidgetsSettings, R.string.pref_Widgets_key, R.string.pref_Widgets_Days_EventSoon_key);
            hidePreference(disabledMoreWidgetsSettings, R.string.pref_Widgets_key, R.string.pref_Widgets_OnClick_key);
            hidePreference(disabledMoreWidgetsSettings, R.string.pref_Widgets_key, R.string.pref_Widgets_Color_WidgetCaption_key);

            //Уведомления
            hidePreference(disabledSelectSources, R.string.pref_Notifications_key, R.string.pref_Notifications_EventSources_key);
            hidePreference(disabledMoreNotifySettings, R.string.pref_Notifications_key, R.string.pref_Notifications_EventInfo_key);
            hidePreference(disabledMoreNotifySettings, R.string.pref_Notifications_key, R.string.pref_Notifications_Priority_key);
            hidePreference(disabledMoreNotifySettings, R.string.pref_Notifications_key, R.string.pref_Notifications_QuickActions_key);
            hidePreference(disabledMoreNotifySettings, R.string.pref_Notifications_key, R.string.pref_Notifications_OnClick_key);
            hidePreference(disabledMoreNotifySettings, R.string.pref_Notifications_key, R.string.pref_Notifications_SmallIconsStyle_key);

            Preference prefNotifyFactsCount = new Preference(new ContextThemeWrapper(this, ContactsEvents.getInstance().preferences_theme.themeMain));
            prefNotifyFactsCount.setKey(getString(R.string.pref_Notifications_FactEvents_Count_key));
            prefNotifyFactsCount.setTitle(R.string.pref_Notifications_FactEvents_Count_title);
            prefNotifyFactsCount.setSummary(R.string.pref_Notifications_FactEvents_Count_summary);
            prefNotifyFactsCount.setIcon(android.R.drawable.ic_menu_day);
            prefNotifyFactsCount.setOnPreferenceClickListener(preference -> {
                selectFactsCount(1);
                return true;
            });
            hideOrAddPreference(!eventsData.preferences_notifications_types.contains(getString(R.string.pref_EventTypes_Facts)), R.string.pref_Notifications_key,
                    R.string.pref_Notifications_FactEvents_Count_key, prefNotifyFactsCount,
                    !disabledMoreNotifySettings ? R.string.pref_Notifications_EventInfo_key : R.string.pref_Notifications_Events_key);


            //Уведомления 2
            hidePreference(!enabledNotifyQ2, 0, R.string.pref_Notifications2_key);

            if (enabledNotifyQ2) {
                hidePreference(disabledSelectSources, R.string.pref_Notifications2_key, R.string.pref_Notifications2_EventSources_key);
                hidePreference(disabledMoreNotifySettings, R.string.pref_Notifications2_key, R.string.pref_Notifications2_EventInfo_key);
                hidePreference(disabledMoreNotifySettings, R.string.pref_Notifications2_key, R.string.pref_Notifications2_Priority_key);
                hidePreference(disabledMoreNotifySettings, R.string.pref_Notifications2_key, R.string.pref_Notifications2_QuickActions_key);
                hidePreference(disabledMoreNotifySettings, R.string.pref_Notifications2_key, R.string.pref_Notifications2_OnClick_key);
                hidePreference(disabledMoreNotifySettings, R.string.pref_Notifications2_key, R.string.pref_Notifications2_SmallIconsStyle_key);

                Preference prefNotify2FactsCount = new Preference(new ContextThemeWrapper(this, ContactsEvents.getInstance().preferences_theme.themeMain));
                prefNotify2FactsCount.setKey(getString(R.string.pref_Notifications2_FactEvents_Count_key));
                prefNotify2FactsCount.setTitle(R.string.pref_Notifications_FactEvents_Count_title);
                prefNotify2FactsCount.setSummary(R.string.pref_Notifications_FactEvents_Count_summary);
                prefNotify2FactsCount.setIcon(android.R.drawable.ic_menu_day);
                prefNotify2FactsCount.setOnPreferenceClickListener(preference -> {
                    selectFactsCount(2);
                    return true;
                });
                hideOrAddPreference(!eventsData.preferences_notifications2_types.contains(getString(R.string.pref_EventTypes_Facts)), R.string.pref_Notifications2_key,
                        R.string.pref_Notifications2_FactEvents_Count_key, prefNotify2FactsCount,
                        !disabledMoreNotifySettings ? R.string.pref_Notifications2_EventInfo_key : R.string.pref_Notifications2_Events_key);
            }

            hidePreference(!eventsData.isFeatureEnabled(Constants.FEATURE_QUIZ), 0, R.string.pref_Quiz_key);
            hidePreference(disabledSelectSources, R.string.pref_Quiz_key, R.string.pref_Quiz_EventSources_key);

            hidePreference(disabledTools, 0, R.string.pref_Tools_key);
            hidePreference(!eventsData.preferences_debug_on, R.string.pref_Tools_key, R.string.pref_Tools_Preferences_Show_key);
            hidePreference(!eventsData.preferences_debug_on, R.string.pref_Tools_Preferences_key, R.string.pref_Tools_Preferences_Show_key);
            hidePreference(disabledTools, 0, R.string.pref_Tools_Events_key);
            hidePreference(!eventsData.preferences_debug_on || eventsData.statLocalEventCount == 0, R.string.pref_Tools_Events_key, R.string.pref_Tools_LocalEvents_Show_key);
            hidePreference(disabledTools || eventsData.statLocalEventCount == 0, R.string.pref_Tools_Events_key, R.string.pref_Tools_LocalEvents_Export_key);
            hidePreference(disabledTools || eventsData.statLocalEventCount == 0, R.string.pref_Tools_Events_key, R.string.pref_Tools_LocalEvents_Clear_key);
            hidePreference(disabledTools, R.string.pref_Tools_Events_key, R.string.pref_Tools_LocalEvents_Import_key);
            hidePreference(disabledTools, R.string.pref_Tools_Events_key, R.string.pref_Tools_Events_Import_key);

            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                hidePreference(DeviceTools.checkNoBatteryOptimization(this), R.string.pref_Help_key, R.string.pref_Help_BatteryOptimization_key);
                hidePreference(true, R.string.pref_Help_key, R.string.pref_Help_ExactAlarmsAccess_key);
            } else {
                hidePreference(DeviceTools.checkCanExactAlarm(this), R.string.pref_Help_key, R.string.pref_Help_ExactAlarmsAccess_key);
                hidePreference(true, R.string.pref_Help_key, R.string.pref_Help_BatteryOptimization_key);
            }
            hidePreference(disabledMoreSettings || DeviceTools.checkNoContactsAccess(this) || DeviceTools.checkNoCalendarAccess(this), R.string.pref_Help_key, R.string.pref_Help_CalendarSync_key);
            hidePreference(!DeviceTools.checkNoNotificationAccess(this), R.string.pref_Help_key, R.string.pref_Help_NotificationsAccess_key);
            hidePreference(!DeviceTools.checkNoContactsAccess(this), R.string.pref_Help_key, R.string.pref_Help_ContactsAccess_key);
            hidePreference(!DeviceTools.checkNoCalendarAccess(this), R.string.pref_Help_key, R.string.pref_Help_CalendarAccess_key);
            hidePreference(Build.VERSION.SDK_INT < Build.VERSION_CODES.O, R.string.pref_Widgets_key, R.string.pref_Widgets_AddWidget_key);

            //Уведомления
            PreferenceScreen prefScreen;
            PreferenceCategory prefCat;
            Preference pref;
            eventsData.preferences_notifications_days.removeAll(new HashSet<String>() {{add("");}});
            boolean isNotifyEnabled = !eventsData.preferences_notifications_days.isEmpty();
            boolean isNotify2Enabled = enabledNotifyQ2 && !eventsData.preferences_notifications2_days.isEmpty();

            List<Integer> prefsNotify = Arrays.asList(
                    R.string.pref_Notifications_Type_key,
                    R.string.pref_Notifications_Priority_key,
                    R.string.pref_Notifications_Events_key,
                    R.string.pref_Notifications_EventSources_key,
                    R.string.pref_Notifications_EventInfo_key,
                    R.string.pref_Notifications_FactEvents_Count_key,
                    R.string.pref_Notifications_AlarmHour_key,
                    R.string.pref_Notifications_QuickActions_key,
                    R.string.pref_Notifications_Ringtone_key,
                    R.string.pref_Notifications_OnClick_key,
                    R.string.pref_Notifications_SmallIconsStyle_key,
                    R.string.pref_Notifications_NotifyTest_key
            );

            List<Integer> prefsNotify2 = Arrays.asList(
                    R.string.pref_Notifications2_Type_key,
                    R.string.pref_Notifications2_Priority_key,
                    R.string.pref_Notifications2_Events_key,
                    R.string.pref_Notifications2_EventSources_key,
                    R.string.pref_Notifications2_EventInfo_key,
                    R.string.pref_Notifications2_FactEvents_Count_key,
                    R.string.pref_Notifications2_AlarmHour_key,
                    R.string.pref_Notifications2_QuickActions_key,
                    R.string.pref_Notifications2_Ringtone_key,
                    R.string.pref_Notifications2_OnClick_key,
                    R.string.pref_Notifications2_SmallIconsStyle_key,
                    R.string.pref_Notifications2_NotifyTest_key
            );

            if (pref_menu_isCompact) {

                prefScreen = (PreferenceScreen) findPreference(getString(R.string.pref_Notifications_key));
                if (prefScreen != null) {
                    for (Integer prefId : prefsNotify) {
                        pref = findPreference(getString(prefId));
                        if (pref != null) pref.setEnabled(isNotifyEnabled);
                    }
                }

                prefScreen = (PreferenceScreen) findPreference(getString(R.string.pref_Notifications2_key));
                if (prefScreen != null) {
                    for (Integer prefId : prefsNotify2) {
                        pref = findPreference(getString(prefId));
                        if (pref != null) pref.setEnabled(isNotify2Enabled);
                    }
                }

                if (eventsData.isFeatureEnabled(Constants.FEATURE_ADV_INFO)) setSummaryForNotifications();

            } else {

                prefCat = (PreferenceCategory) findPreference(getString(R.string.pref_Notifications_key));
                if (prefCat != null && !isNotifyEnabled) {
                    for (Integer prefId : prefsNotify) {
                        pref = findPreference(getString(prefId));
                        if (pref != null) prefCat.removePreference(pref);
                    }
                }

                prefCat = (PreferenceCategory) findPreference(getString(R.string.pref_Notifications2_key));
                if (prefCat != null && !isNotify2Enabled) {
                    for (Integer prefId : prefsNotify2) {
                        pref = findPreference(getString(prefId));
                        if (pref != null) prefCat.removePreference(pref);
                    }
                }

            }

        } catch (Exception e) {
            Log.e(TAG, e.getMessage(), e);
            ToastExpander.showDebugMsg(this, StringUtils.getMethodName(3) + ": " + e);
        }
    }

    private void setSummaryUpdate() {

        try {
            if (!eventsData.isFeatureEnabled(Constants.FEATURE_ADV_INFO)) return;

            SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(this);

            //Язык
            List<String> langEntries = Arrays.asList(getResources().getStringArray(R.array.pref_Language_entries));
            List<String> langValues = Arrays.asList(getResources().getStringArray(R.array.pref_Language_values));
            String currentValue = preferences.getString(getString(R.string.pref_Language_key), getString(R.string.pref_Language_default));
            String value = langEntries.get(langValues.indexOf(currentValue));
            updateSummary(R.string.pref_Language_key, value, getString(R.string.pref_Language_description), 0, 0);

            //Тема
            List<String> themeEntries = Arrays.asList(getResources().getStringArray(R.array.pref_Theme_entries));
            List<String> themeValues = Arrays.asList(getResources().getStringArray(R.array.pref_Theme_values));
            List<Integer> themeColors = getResourceColorList(this, R.array.pref_Theme_colors);
            currentValue = preferences.getString(getString(R.string.pref_Theme_key), getString(R.string.pref_Theme_default));
            int index = themeValues.indexOf(currentValue);
            if (index > -1) {
                value = themeEntries.get(index);
                @ColorInt int color = themeColors.get(index);
                updateSummary(R.string.pref_Theme_key, value, getString(R.string.pref_Theme_description), color, 0);
            }

            //Иконка приложения
            setSummaryForIcon();

            //Набор иконок
            List<String> packEntries = new ArrayList<>(Arrays.asList(getResources().getStringArray(R.array.pref_IconPack_entries)));
            List<String> packValues = new ArrayList<>(Arrays.asList(getResources().getStringArray(R.array.pref_IconPack_values)));
            List<Integer> packIcons = getResourceList(this, R.array.pref_IconPack_photos);
            index = packValues.indexOf(String.valueOf(preferences.getInt(getString(R.string.pref_IconPack_key), 0)));
            if (index > - 1) {
                value = packEntries.get(index);
                @DrawableRes int drawable = packIcons.get(index);
                updateSummary(R.string.pref_IconPack_key, value, getString(R.string.pref_IconPack_description), 0, drawable);
            }

            //Форматы имени
            setSummaryForList(
                    R.string.pref_List_NameFormat_key, R.string.pref_List_NameFormat_default, R.string.pref_List_NameFormat_description,
                    R.array.pref_List_NameFormat_entries, R.array.pref_List_NameFormat_values);
            setSummaryForList(
                    R.string.pref_CustomEvents_Rules_Calendars_NameFormat_key, R.string.pref_List_NameFormat_default, R.string.pref_List_NameFormat_description,
                    R.array.pref_List_NameFormat_entries, R.array.pref_List_NameFormat_values);
            setSummaryForList(
                    R.string.pref_CustomEvents_Rules_LocalFiles_NameFormat_key, R.string.pref_List_NameFormat_default, R.string.pref_List_NameFormat_description,
                    R.array.pref_List_NameFormat_entries, R.array.pref_List_NameFormat_values);

            //Формат даты
            setSummaryForList(
                    R.string.pref_List_DateFormat_key, R.string.pref_List_DateFormat_default, R.string.pref_List_DateFormat_description,
                    R.array.pref_List_DateFormat_entries, R.array.pref_List_DateFormat_values);

            //Размер локальных фото
            Preference pref = findPreference(getString(R.string.pref_LocalEvents_PhotoSize_key));
            if (pref instanceof CustomSeekBarPreference) {
                CustomSeekBarPreference seek = (CustomSeekBarPreference) pref;
                seek.updateSummary(-1);
            }

            //Источники событий. Аккаунты контактов
            setSummaryForAccounts();

            //Календари
            setSummaryForCalendars(Constants.Type_MultiEvent);
            setSummaryForCalendars(Constants.EventType_BirthDay);
            setSummaryForCalendars(Constants.EventType_Other);
            setSummaryForCalendars(Constants.EventType_Holiday);

            //Файлы
            setSummaryForFiles(Constants.Type_MultiEvent);
            setSummaryForFiles(Constants.EventType_BirthDay);
            setSummaryForFiles(Constants.EventType_Other);
            setSummaryForFiles(Constants.EventType_Holiday);

            //Нераспознанные события
            setSummaryForList(
                    R.string.pref_CustomEvents_Rules_Unrecognized_key, R.string.pref_CustomEvents_Rules_Unrecognized_default, R.string.pref_CustomEvents_Rules_Unrecognized_summary,
                    R.array.pref_CustomEvents_Rules_Unrecognized_entries, R.array.pref_CustomEvents_Rules_Unrecognized_values);

            //Правила распознавания имён
            String storedValue = preferences.getString(getString(R.string.pref_CustomEvents_Birthday_Calendars_Rules_key), getString(R.string.pref_CustomEvents_Birthday_Calendars_Rules_default));
            if (!StringUtils.hasContent(storedValue)) {
                storedValue = getString(R.string.pref_CustomEvents_Birthday_Calendars_Rules_default);
            }
            storedValue = storedValue.replace("|", "\n");
            updateSummary(R.string.pref_CustomEvents_Birthday_Calendars_Rules_key,
                    storedValue, getString(R.string.pref_CustomEvents_Birthday_Calendars_Rules_summary), 0, 0);

            //Траурная лента
            setSummaryForList(
                    R.string.pref_List_SadPhoto_key, R.string.pref_List_SadPhoto_default, R.string.pref_List_SadPhoto_summary,
                    R.array.pref_List_SadPhoto_entries, R.array.pref_List_SadPhoto_values);

            //Свои наименования
            setSummaryForLabels(R.string.pref_CustomEvents_Birthday_Labels_key, R.string.pref_CustomEvents_Birthday_Labels_summary);
            setSummaryForLabels(R.string.pref_CustomEvents_Anniversary_Labels_key, R.string.pref_CustomEvents_Anniversary_Labels_summary);
            setSummaryForLabels(R.string.pref_CustomEvents_NameDay_Labels_key, R.string.pref_CustomEvents_NameDay_Labels_summary);
            setSummaryForLabels(R.string.pref_CustomEvents_Crowning_Labels_key, R.string.pref_CustomEvents_Crowning_Labels_summary);
            setSummaryForLabels(R.string.pref_CustomEvents_Death_Labels_key, R.string.pref_CustomEvents_Death_Labels_summary);
            setSummaryForLabels(R.string.pref_CustomEvents_Another_Labels_key, R.string.pref_CustomEvents_Another_Labels_summary);
            setSummaryForLabels(R.string.pref_CustomEvents_Holiday_Labels_key, R.string.pref_CustomEvents_Holiday_Labels_summary);
            setSummaryForLabels(R.string.pref_CustomEvents_Other_Labels_key, R.string.pref_CustomEvents_Other_Labels_summary);
            setSummaryForLabels(R.string.pref_CustomEvents_Custom1_Labels_key, R.string.pref_CustomEvents_Custom_Labels_summary);
            setSummaryForLabels(R.string.pref_CustomEvents_Custom2_Labels_key, R.string.pref_CustomEvents_Custom_Labels_summary);
            setSummaryForLabels(R.string.pref_CustomEvents_Custom3_Labels_key, R.string.pref_CustomEvents_Custom_Labels_summary);
            setSummaryForLabels(R.string.pref_CustomEvents_Custom4_Labels_key, R.string.pref_CustomEvents_Custom_Labels_summary);
            setSummaryForLabels(R.string.pref_CustomEvents_Custom5_Labels_key, R.string.pref_CustomEvents_Custom_Labels_summary);

            //Встроенные справочники
            setSummaryForEmbeddedSources();

            //Список событий. Типы событий
            setSummaryForMultiList(
                    R.string.pref_List_Events_key, R.array.pref_EventTypes_values_default, R.string.pref_List_EventTypes_summary,
                    eventsData.getEventTypesWithEmoji(), R.array.pref_List_EventTypes_values);

            //Источники событий для списка
            setSummaryForEventSources(R.string.pref_List_EventSources_key, R.string.pref_List_EventSources_description);

            //Предыдущие события
            setSummaryForList(
                    R.string.pref_List_PrevEvents_key, R.string.pref_List_PrevEvents_default, R.string.pref_List_PrevEvents_summary,
                    R.array.pref_List_PrevEvents_entries, R.array.pref_List_PrevEvents_values);

            //Глубина поиска
            setSummaryForList(
                    R.string.pref_List_SearchDepth_key, R.string.pref_List_SearchDepth_default, R.string.pref_List_SearchDepth_summary,
                    R.array.pref_List_SearchDepth_entries, R.array.pref_List_SearchDepth_values);

            //Виджеты. Период обновления
            setSummaryForList(
                    R.string.pref_Widgets_UpdateInterval_key, R.string.pref_Widgets_UpdateInterval_default, R.string.pref_Widgets_UpdateInterval_summary,
                    R.array.pref_Widgets_UpdateInterval_entries, R.array.pref_Widgets_UpdateInterval_values);

            //Уведомления
            setSummaryForNotifications();

            //Викторина
            setSummaryForQuizQuestions();
            setSummaryForList(
                    R.string.pref_Quiz_Difficulty_key, R.integer.pref_Quiz_Difficulty_default, R.string.pref_Quiz_Difficulty_summary,
                    R.array.pref_Quiz_Difficulty_values, R.array.pref_Quiz_Difficulty_values);
            setSummaryForEventSources(R.string.pref_Quiz_EventSources_key, R.string.pref_Quiz_EventSources_summary);
            setSummaryForList(
                    R.string.pref_Quiz_AutoNext_key, R.integer.pref_Quiz_AutoNext_default, R.string.pref_Quiz_AutoNext_summary,
                    R.array.pref_Quiz_AutoNext_entries, R.array.pref_Quiz_AutoNext_values);

        } catch (Exception e) {
            Log.e(TAG, e.getMessage(), e);
            ToastExpander.showDebugMsg(this, StringUtils.getMethodName(3) + ": " + e);
        }
    }

    private void setSummaryForNotifications() {
        if (!eventsData.isFeatureEnabled(Constants.FEATURE_ADV_INFO)) return;

        //Источники событий
        setSummaryForEventSources(R.string.pref_Notifications_EventSources_key, R.string.pref_Notifications_EventSources_description);
        setSummaryForEventSources(R.string.pref_Notifications2_EventSources_key, R.string.pref_Notifications_EventSources_description);

        //Сроки уведомлений
        setSummaryForMultiList(
                R.string.pref_Notifications_Days_key, R.array.pref_Notifications_Days_values_default, R.string.pref_Notifications_Days_summary,
                R.array.pref_Notifications_Days_entries, R.array.pref_Notifications_Days_values);
        setSummaryForMultiList(
                R.string.pref_Notifications2_Days_key, R.array.pref_Notifications2_Days_values_default, R.string.pref_Notifications_Days_summary,
                R.array.pref_Notifications_Days_entries, R.array.pref_Notifications_Days_values);

        //Типы событий
        setSummaryForMultiList(
                R.string.pref_Notifications_Events_key, R.array.pref_EventTypes_values_default, R.string.pref_Notifications_EventTypes_summary,
                eventsData.getEventTypesWithEmojiForNotify(), R.array.pref_Notifications_EventTypes_values);
        setSummaryForMultiList(
                R.string.pref_Notifications2_Events_key, R.array.pref_EventTypes_values_default, R.string.pref_Notifications_EventTypes_summary,
                eventsData.getEventTypesWithEmojiForNotify(), R.array.pref_Notifications_EventTypes_values);

        //Время уведомления
        setSummaryForNotificationsAlarmHour();

        //Мелодия
        setSummaryForNotificationsRingtone();
    }

    private void setSummaryForNotificationsAlarmHour() {
        if (!eventsData.isFeatureEnabled(Constants.FEATURE_ADV_INFO)) return;

        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, eventsData.preferences_notifications_alarm_hour);
        cal.set(Calendar.MINUTE, eventsData.preferences_notifications_alarm_minute);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        updateSummary(R.string.pref_Notifications_AlarmHour_key, DateFormat.getTimeFormat(this).format(cal.getTime()), getString(R.string.pref_Notifications_AlarmHour_summary), 0, 0);

        cal.set(Calendar.HOUR_OF_DAY, eventsData.preferences_notifications2_alarm_hour);
        cal.set(Calendar.MINUTE, eventsData.preferences_notifications2_alarm_minute);
        updateSummary(R.string.pref_Notifications2_AlarmHour_key, DateFormat.getTimeFormat(this).format(cal.getTime()), getString(R.string.pref_Notifications_AlarmHour_summary), 0, 0);
    }

    private void setSummaryForNotificationsRingtone() {
        if (!eventsData.isFeatureEnabled(Constants.FEATURE_ADV_INFO)) return;

        String currentRingtone = eventsData.preferences_notifications_ringtone.isEmpty()
                ? getString(R.string.pref_Notifications_Ringtone_choice_silent)
                : getRingtoneDisplayTitle(Uri.parse(eventsData.preferences_notifications_ringtone));
        updateSummary(R.string.pref_Notifications_Ringtone_key, currentRingtone, getString(R.string.pref_Notifications_Ringtone_summary), 0, 0);

        currentRingtone = eventsData.preferences_notifications2_ringtone.isEmpty()
                ? getString(R.string.pref_Notifications_Ringtone_choice_silent)
                : getRingtoneDisplayTitle(Uri.parse(eventsData.preferences_notifications2_ringtone));
        updateSummary(R.string.pref_Notifications2_Ringtone_key, currentRingtone, getString(R.string.pref_Notifications_Ringtone_summary), 0, 0);
    }

    private String getRingtoneDisplayTitle(Uri ringtoneUri) {
        if (ringtoneUri == null) return getString(R.string.pref_Notifications_Ringtone_choice_silent);

        // 1. FileProvider URI — обрабатываем отдельно
        if (isFileProviderUri(ringtoneUri)) {
            return getDisplayNameFromUri(ringtoneUri);
        }

        // 2. Системный рингтон через RingtoneManager
        Ringtone ringtone = RingtoneManager.getRingtone(this, ringtoneUri);
        if (ringtone == null) return getFallbackRingtoneName(ringtoneUri);

        try {
            String title = ringtone.getTitle(this);
            if (title != null && !title.isEmpty()) return title;
        } catch (Exception e) {
            Log.w(TAG, "getTitle() failed for " + ringtoneUri, e);
        } finally {
            ringtone.stop();
        }

        // 3. Фолбэк
        return getFallbackRingtoneName(ringtoneUri);
    }

    private void setSummaryForAccounts() {

        try {
            if (!eventsData.isFeatureEnabled(Constants.FEATURE_ADV_INFO)) return;

            String value;
            if (eventsData.preferences_Accounts.isEmpty()) {
                value = getString(R.string.msg_all);
            } else if(eventsData.preferences_Accounts.contains(Constants.account_none)) {
                value = getString(R.string.msg_none);
            } else {
                StringBuilder result = new StringBuilder();
                boolean first = true;

                for (String account : eventsData.preferences_Accounts) {
                    int indexParen = account.indexOf(" (");
                    String name = account;
                    if (indexParen != -1) {
                        name = account.substring(0, indexParen);
                    }
                    if (!first) result.append("\n");
                    first = false;
                    result.append(name);
                }
                value = result.toString();
            }
            updateSummary(R.string.pref_Accounts_key, value, getString(R.string.pref_Accounts_summary), 0, 0);

        } catch (Exception e) {
            Log.e(TAG, e.getMessage(), e);
            ToastExpander.showDebugMsg(this, StringUtils.getMethodName(3) + ": " + e);
        }
    }

    private void setSummaryForCalendars(String eventType) {

        try {
            if (!eventsData.isFeatureEnabled(Constants.FEATURE_ADV_INFO)) return;

            StringBuilder valueBuilder = new StringBuilder();
            if (eventsData.map_calendars.isEmpty()) AppDateUtils.fillCalendarList(eventsData.getContext(), eventsData.map_calendars, eventsData.map_calendars_colors);
            int prefKey = 0;
            Set<String> calendars = null;

            switch (eventType) {
                case Constants.Type_MultiEvent:
                    prefKey = R.string.pref_CustomEvents_MultiType_Calendars_key;
                    calendars = eventsData.preferences_MultiType_calendars;
                    break;
                case Constants.EventType_BirthDay:
                    prefKey = R.string.pref_CustomEvents_Birthday_Calendars_key;
                    calendars = eventsData.preferences_BirthDay_calendars;
                    break;
                case Constants.EventType_Other:
                    prefKey = R.string.pref_CustomEvents_Other_Calendars_key;
                    calendars = eventsData.preferences_OtherEvent_calendars;
                    break;
                case Constants.EventType_Holiday:
                    prefKey = R.string.pref_CustomEvents_Holiday_Calendars_key;
                    calendars = eventsData.preferences_HolidayEvent_calendars;
                    break;
            }

            if (prefKey != 0 && calendars != null) {
                if (calendars.isEmpty()) {
                    if (!eventsData.map_calendars.isEmpty()) {
                        valueBuilder.append(getString(R.string.msg_not_selected));
                    } else {
                        valueBuilder.append(getString(R.string.msg_none));
                    }
                } else {
                    for (String id : calendars) {
                        String calData = eventsData.map_calendars.get(id);
                        if (calData != null) {
                            if (valueBuilder.length() > 0) valueBuilder.append("\n");
                            String[] calInfo = StringUtils.getKeyParts(calData);
                            valueBuilder.append(calInfo[0]);
                        } else valueBuilder.append(id);
                    }
                }
                updateSummary(prefKey, valueBuilder.toString(), getString(R.string.pref_CustomEvents_Calendars_summary), 0, 0);
            }

        } catch (Exception e) {
            Log.e(TAG, e.getMessage(), e);
            ToastExpander.showDebugMsg(this, StringUtils.getMethodName(3) + ": " + e);
        }
    }

    private void setSummaryForFiles(String eventType) {

        try {
            if (!eventsData.isFeatureEnabled(Constants.FEATURE_ADV_INFO)) return;

            StringBuilder valueBuilder = new StringBuilder();
            int prefKey = 0;
            @StringRes int summaryKey = 0;
            Set<String> files = null;

            switch (eventType) {
                case Constants.Type_MultiEvent:
                    prefKey = R.string.pref_CustomEvents_MultiType_LocalFiles_key;
                    summaryKey = R.string.pref_CustomEvents_MultiType_LocalFiles_summary;
                    files = eventsData.preferences_MultiType_files;
                    break;
                case Constants.EventType_BirthDay:
                    prefKey = R.string.pref_CustomEvents_Birthday_LocalFiles_key;
                    summaryKey = R.string.pref_CustomEvents_Birthday_LocalFiles_summary;
                    files = eventsData.preferences_Birthday_files;
                    break;
                case Constants.EventType_Other:
                    prefKey = R.string.pref_CustomEvents_Other_LocalFiles_key;
                    summaryKey = R.string.pref_CustomEvents_LocalFiles_summary;
                    files = eventsData.preferences_OtherEvent_files;
                    break;
                case Constants.EventType_Holiday:
                    prefKey = R.string.pref_CustomEvents_Holiday_LocalFiles_key;
                    summaryKey = R.string.pref_CustomEvents_LocalFiles_summary;
                    files = eventsData.preferences_HolidayEvent_files;
                    break;
            }
            if (prefKey != 0 && summaryKey != 0 && files != null) {
                if (files.isEmpty()) {
                    valueBuilder.append(getString(R.string.msg_no_files_selected).trim());
                } else {
                    for (String file : files) {
                        String filePath = StringUtils.substringBefore(file, "|");
                        int indexFilename = filePath.lastIndexOf("/");
                        if (valueBuilder.length() != 0) valueBuilder.append("\n");
                        valueBuilder.append(indexFilename > -1 ? filePath.substring(indexFilename + 1) : filePath);
                    }
                }
                updateSummary(prefKey, valueBuilder.toString(), getString(summaryKey), 0, 0);
            }

        } catch (Exception e) {
            Log.e(TAG, e.getMessage(), e);
            ToastExpander.showDebugMsg(this, StringUtils.getMethodName(3) + ": " + e);
        }
    }

    private void setSummaryForIcon() {
        if (!eventsData.isFeatureEnabled(Constants.FEATURE_ADV_INFO)) return;

        List<String> iconEntries = new ArrayList<>(Arrays.asList(getResources().getStringArray(R.array.pref_Icon_entries)));
        List<String> iconValues = new ArrayList<>(Arrays.asList(getResources().getStringArray(R.array.pref_Icon_values)));
        List<Integer> icons = getResourceList(this, R.array.pref_Icon_photos);
        SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(this);
        String currentValue = preferences.getString(getString(R.string.pref_Icon_key), getString(R.string.pref_Icon_default));
        int index = iconValues.indexOf(currentValue);
        if (index > - 1) {
            String value = iconEntries.get(index);
            @DrawableRes int drawable = icons.get(index);
            updateSummary(R.string.pref_Icon_key, value, getString(R.string.pref_Icon_description), 0, drawable);
        }
    }

    private void setSummaryForLabels(@StringRes int prefKey, @StringRes int prefSummaryKey) {

        try {
            if (!eventsData.isFeatureEnabled(Constants.FEATURE_ADV_INFO)) return;

            SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(this);
            Preference pref = findPreference(getString(prefKey));
            if (pref != null) {
                pref.setOnPreferenceChangeListener((preference, newValue) ->
                        updateSummary(prefKey, newValue.toString(), getString(prefSummaryKey), 0, 0));
                updateSummary(prefKey, preferences.getString(getString(prefKey), ""), getString(prefSummaryKey), 0, 0);
            }

        } catch (Exception e) {
            Log.e(TAG, e.getMessage(), e);
            ToastExpander.showDebugMsg(this, StringUtils.getMethodName(3) + ": " + e);
        }
    }

    private void setSummaryForList(@StringRes int prefKey, @AnyRes int prefDefaultKey, @StringRes int prefSummaryKey,
                                   @ArrayRes int prefEntries, @ArrayRes int prefValues) {

        try {
            if (!eventsData.isFeatureEnabled(Constants.FEATURE_ADV_INFO)) return;

            SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(this);
            Preference pref = findPreference(getString(prefKey));
            if (pref == null) return;

            List<String> arrayEntries = new ArrayList<>(Arrays.asList(getResources().getStringArray(prefEntries)));
            List<String> arrayValues = new ArrayList<>(Arrays.asList(getResources().getStringArray(prefValues)));
            if (arrayEntries.size() != arrayValues.size()) return;
            pref.setOnPreferenceChangeListener((preference, newValue) -> {
                if (arrayValues.contains(newValue.toString())) {
                    String realValue = arrayEntries.get(arrayValues.indexOf(newValue.toString()));
                    return updateSummary(prefKey, realValue, getString(prefSummaryKey), 0, 0);
                } else {return false;}
            });
            final String currentValue = preferences.getString(getString(prefKey), getResourceString(prefDefaultKey));
            if (arrayValues.contains(currentValue)) {
                final String value = arrayEntries.get(arrayValues.indexOf(currentValue));
                updateSummary(prefKey, value, getString(prefSummaryKey), 0, 0);
            }

        } catch (Exception e) {
            Log.e(TAG, e.getMessage(), e);
            ToastExpander.showDebugMsg(this, StringUtils.getMethodName(3) + ": " + e);
        }
    }

    private void setSummaryForMultiList(@StringRes int prefKey, @ArrayRes int prefDefaultKey, @StringRes int prefSummaryKey,
            @ArrayRes int prefEntries, @ArrayRes int prefValues) {

        try {
            if (!eventsData.isFeatureEnabled(Constants.FEATURE_ADV_INFO)) return;

            SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(this);
            Preference pref = findPreference(getString(prefKey));
            if (pref == null) return;

            String[] entriesArr = getResources().getStringArray(prefEntries);
            String[] valuesArr = getResources().getStringArray(prefValues);
            String[] defaultArr = getResources().getStringArray(prefDefaultKey);
            if (entriesArr.length != valuesArr.length) return;

            pref.setOnPreferenceChangeListener((preference, newValue) -> {
                if (!(newValue instanceof Set<?>)) return false;

                @SuppressWarnings("unchecked")
                Set<String> newValues = (Set<String>) newValue;

                List<String> displayNames = new ArrayList<>();
                for (int i = 0; i < entriesArr.length; i++) {
                    if (newValues.contains(valuesArr[i])) displayNames.add(entriesArr[i]);
                }

                String summary = TextUtils.join("\n", displayNames);
                return updateSummary(prefKey, summary, getString(prefSummaryKey), 0, 0);
            });

            Set<String> currentValue = preferences.getStringSet(getString(prefKey), new HashSet<>(Arrays.asList(defaultArr)));

            List<String> displayNames = new ArrayList<>();
            for (int i = 0; i < entriesArr.length; i++) {
                if (currentValue.contains(valuesArr[i])) displayNames.add(entriesArr[i]);
            }

            String summary = TextUtils.join("\n", displayNames);
            updateSummary(prefKey, summary, getString(prefSummaryKey), 0, 0);

        } catch (Exception e) {
            Log.e(TAG, e.getMessage(), e);
            ToastExpander.showDebugMsg(this, StringUtils.getMethodName(3) + ": " + e);
        }
    }

    private void setSummaryForMultiList(@StringRes int prefKey, @ArrayRes int prefDefaultKey, @StringRes int prefSummaryKey,
                                        @NonNull ArrayList<String> prefEntries, @ArrayRes int prefValues) {

        try {
            if (!eventsData.isFeatureEnabled(Constants.FEATURE_ADV_INFO)) return;

            SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(this);
            Preference pref = findPreference(getString(prefKey));
            if (pref == null) return;

            String[] entriesArr = prefEntries.toArray(new String[0]);
            String[] valuesArr = getResources().getStringArray(prefValues);
            String[] defaultArr = getResources().getStringArray(prefDefaultKey);
            if (entriesArr.length != valuesArr.length) return;

            pref.setOnPreferenceChangeListener((preference, newValue) -> {
                if (!(newValue instanceof Set<?>)) return false;

                @SuppressWarnings("unchecked")
                Set<String> newValues = (Set<String>) newValue;

                List<String> displayNames = new ArrayList<>();
                for (int i = 0; i < entriesArr.length; i++) {
                    if (newValues.contains(valuesArr[i])) displayNames.add(entriesArr[i]);
                }

                String summary = TextUtils.join("\n", displayNames);
                return updateSummary(prefKey, summary, getString(prefSummaryKey), 0, 0);
            });

            Set<String> currentValue = preferences.getStringSet(getString(prefKey), new HashSet<>(Arrays.asList(defaultArr)));

            List<String> displayNames = new ArrayList<>();
            for (int i = 0; i < entriesArr.length; i++) {
                if (currentValue.contains(valuesArr[i])) displayNames.add(entriesArr[i]);
            }

            String summary = TextUtils.join("\n", displayNames);
            updateSummary(prefKey, summary, getString(prefSummaryKey), 0, 0);

        } catch (Exception e) {
            Log.e(TAG, e.getMessage(), e);
            ToastExpander.showDebugMsg(this, StringUtils.getMethodName(3) + ": " + e);
        }
    }

    private void setSummaryForEventSources(@StringRes int prefKey, @StringRes int prefSummaryKey) {
        //Добавлять и в onCreate и в getSelectedSources

        try {
            if (!eventsData.isFeatureEnabled(Constants.FEATURE_ADV_INFO)) return;

            SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(this);
            Preference pref = findPreference(getString(prefKey));
            if (pref == null) return;

            final ContactsEvents.EventSources eventSources = eventsData.new EventSources();
            eventSources.loadEventSources(getString(prefKey));
            List<String> eventSourcesHashes = eventSources.getHashes();

            Set<String> currentValue = preferences.getStringSet(getString(prefKey), new HashSet<>());
            List<String> displayNames = new ArrayList<>();
            for (int i = 0; i < eventSourcesHashes.size(); i++) {
                String hash = eventSourcesHashes.get(i);
                if (currentValue.contains(hash)) {
                    displayNames.add(StringUtils.substringBefore(eventSources.getTitles().get(i), " ["));
                }
            }
            String summary = displayNames.isEmpty() ? getString(R.string.msg_all) : TextUtils.join("\n", displayNames);
            updateSummary(prefKey, summary, getString(prefSummaryKey), 0, 0);

        } catch (Exception e) {
            Log.e(TAG, e.getMessage(), e);
            ToastExpander.showDebugMsg(this, StringUtils.getMethodName(3) + ": " + e);
        }

    }

    private void setSummaryForEmbeddedSource(@StringRes int prefKey, @StringRes int prefSummaryKey, @NonNull Set<String> preferences, @NonNull String packPrefix, @NonNull String eventIdHashPrefix) {
        try {

            List<String> selectedSources = getEmbeddedPacksTitles(preferences, packPrefix, eventIdHashPrefix);

            if (prefKey != 0 && prefSummaryKey != 0) {
                final String summary = selectedSources.isEmpty() ? getString(R.string.msg_no_files_selected).trim() : TextUtils.join("\n", selectedSources);
                updateSummary(prefKey, summary, getString(prefSummaryKey), 0, 0);
            }

        } catch (Exception e) {
            Log.e(TAG, e.getMessage(), e);
            ToastExpander.showDebugMsg(this, StringUtils.getMethodName(3) + ": " + e);
        }
    }

    private void setSummaryForEmbeddedSources() {
        if (!eventsData.isFeatureEnabled(Constants.FEATURE_ADV_INFO)) return;

        setSummaryForEmbeddedSource(
                R.string.pref_Holidays_key, R.string.pref_CustomEvents_Holiday_Public_Labels_summary,
                eventsData.preferences_HolidayEvent_ids, Constants.STRING_TYPE_HOLIDAY, Constants.eventSourceHolidayPrefix);
        setSummaryForEmbeddedSource(
                R.string.pref_Other_Holidays_key, R.string.pref_CustomEvents_Holiday_Other_Labels_summary,
                eventsData.preferences_HolidayEvent_Other_ids, Constants.STRING_TYPE_OTHER_HOLIDAY, Constants.eventSourceHolidayPrefix);
        setSummaryForEmbeddedSource(
                R.string.pref_CustomEvents_Other_Embedded_key, R.string.pref_CustomEvents_Other_Embedded_summary,
                eventsData.preferences_OtherEvent_ids, Constants.STRING_TYPE_OTHER_EVENT, Constants.eventSourceOtherEventPrefix);
        setSummaryForEmbeddedSource(
                R.string.pref_Facts_key, R.string.pref_CustomEvents_Fact_Bundled_Labels_summary,
                eventsData.preferences_FactEvent_ids, Constants.STRING_TYPE_FACT, Constants.eventSourceFactPrefix);
    }

    private void setSummaryForQuizQuestions() {

        try {
            if (!eventsData.isFeatureEnabled(Constants.FEATURE_ADV_INFO)) return;

            List<String> selectedQuestions = new ArrayList<>();
            for (QuizActivity.QuestionType type : QuizActivity.QuestionType.values()) {
                if (eventsData.preferences_quiz_questions.contains(type.getCode(this))) {
                    selectedQuestions.add(type.getDisplayName(this));
                }
            }
            String summary = selectedQuestions.isEmpty() ? getString(R.string.msg_all) : TextUtils.join("\n", selectedQuestions);
            updateSummary(R.string.pref_Quiz_Questions_key, summary, getString(R.string.pref_Quiz_Questions_summary), 0, 0);

        } catch (Exception e) {
            Log.e(TAG, e.getMessage(), e);
            ToastExpander.showDebugMsg(this, StringUtils.getMethodName(3) + ": " + e);
        }
    }

    /** Обновляет summary для настройки
     * @param prefKey Ключ настройки
     * @param value Новое значение summary
     * @param template Шаблон (значение по-умолчанию)
     * @param colorCircle Цвет кружка, который необходимо нарисовать до значения
     * @param drawable Маленькое изображение, которое необходимо вывести до значения
     * @return Обновление произошло без ошибки
     */
    private boolean updateSummary(@StringRes int prefKey, Object value, @NonNull String template, @ColorInt int colorCircle, @DrawableRes int drawable) {

        try {

            if (!eventsData.isFeatureEnabled(Constants.FEATURE_ADV_INFO)) return false;

            Preference pref = findPreference(getString(prefKey));
            if (pref == null) return false;
            String newValue = value.toString();
            String textBeforeValue = template;
            if (!template.isEmpty() && (!newValue.isEmpty() || colorCircle != 0 || drawable != 0)) textBeforeValue += ":\n";
            if (colorCircle != 0 || drawable != 0) textBeforeValue += "@ ";
            String fullText = textBeforeValue + newValue;

            SpannableString spannable = new SpannableString(fullText);
            if (pref.isEnabled()) {
                spannable.setSpan(new StyleSpan(Typeface.BOLD), textBeforeValue.length(), fullText.length(), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
                spannable.setSpan(new ForegroundColorSpan(ta.getColor(R.styleable.Theme_colorAccent, 0)), textBeforeValue.length(), fullText.length(), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
            }

            if (colorCircle != 0) {

                int borderColor;
                if ((Color.red(colorCircle) + Color.green(colorCircle) + Color.blue(colorCircle)) > 60) {
                    borderColor = Color.rgb(
                            Color.red(colorCircle) * 192 / 256,
                            Color.green(colorCircle) * 192 / 256,
                            Color.blue(colorCircle) * 192 / 256);
                } else {
                    borderColor = Color.rgb(
                            192,
                            192,
                            192);
                }

                GradientDrawable oval = new GradientDrawable();
                oval.setShape(GradientDrawable.OVAL);
                int targetSize = (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 12, getResources().getDisplayMetrics());
                oval.setSize(targetSize, targetSize);
                oval.setColor(colorCircle);
                oval.setStroke((int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 1, displayMetrics), borderColor);
                oval.setBounds(0, 0, oval.getIntrinsicWidth(), oval.getIntrinsicHeight());

                spannable.setSpan(
                        new ImageSpan(oval, ImageSpan.ALIGN_BASELINE),
                        fullText.indexOf("@"), fullText.indexOf("@") + 1,
                        Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
                );

            } else if (drawable != 0) {

                Drawable icon = ContextCompat.getDrawable(this, drawable);
                if (icon != null) {
                    // 1. Конвертируем в Bitmap
                    Bitmap original = drawableToBitmap(icon);

                    Bitmap finalBitmap;

                    // 2. Проверяем, квадратный ли исходник
                    if (original.getWidth() == original.getHeight()) {
                        // Квадратный — используем как есть
                        finalBitmap = original;
                    } else {
                        // Не квадратный — обрезаем по 1/3 слева и справа
                        int cut = original.getWidth() / 3;
                        int newWidth = original.getWidth() - 2 * cut;
                        int newHeight = original.getHeight();

                        // Защита от некорректных размеров
                        if (newWidth <= 0 || newHeight <= 0) {
                            // На всякий случай — используем оригинал
                            finalBitmap = original;
                        } else {
                            finalBitmap = Bitmap.createBitmap(original, cut, 0, newWidth, newHeight);
                        }
                    }

                    // 3. Масштабируем с сохранением пропорций до targetSize
                    int targetSizePx = (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 14, getResources().getDisplayMetrics());
                    float scale = Math.min((float) targetSizePx / finalBitmap.getWidth(), (float) targetSizePx / finalBitmap.getHeight());
                    int scaledWidth = (int) (finalBitmap.getWidth() * scale);
                    int scaledHeight = (int) (finalBitmap.getHeight() * scale);
                    Bitmap scaled = Bitmap.createScaledBitmap(finalBitmap, scaledWidth, scaledHeight, true);

                    // 4. Создаём Drawable и устанавливаем bounds
                    BitmapDrawable drawableForSpan = new BitmapDrawable(getResources(), scaled);
                    drawableForSpan.setBounds(0, 0, scaledWidth, scaledHeight);

                    // 5. Вставляем в Spannable
                    int pos = fullText.indexOf("@");
                    if (pos >= 0) {
                        spannable.setSpan(
                                new ImageSpan(drawableForSpan, Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q ? ImageSpan.ALIGN_CENTER : ImageSpan.ALIGN_BASELINE),
                                pos, pos + 1, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
                        );
                    }
                }

            }

            pref.setSummary(spannable);

            return true;

        } catch (Exception e) {
            Log.e(TAG, e.getMessage(), e);
            ToastExpander.showDebugMsg(this, StringUtils.getMethodName(3) + ": " + e);
            return false;
        }
    }

    static Bitmap drawableToBitmap(Drawable drawable) {
        if (drawable instanceof BitmapDrawable) {
            return ((BitmapDrawable) drawable).getBitmap();
        }

        int width = drawable.getIntrinsicWidth() <= 0 ? 1 : drawable.getIntrinsicWidth();
        int height = drawable.getIntrinsicHeight() <= 0 ? 1 : drawable.getIntrinsicHeight();

        Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        drawable.setBounds(0, 0, canvas.getWidth(), canvas.getHeight());
        drawable.draw(canvas);
        return bitmap;
    }

    /** Скрыть настройку по условию
     * @param condition Условие скрытия настройки
     * @param parentId ID родителя, где находится настройка. Может быть PreferenceScreen или PreferenceCategory
     * @param resId ID настройки
     */
    void hidePreference(boolean condition, @StringRes int parentId, @StringRes int resId) {

        try {

            if (!condition) return;

            Preference pref = findPreference(getString(resId));
            if (pref != null) {
                Preference prefParent = null;
                if (parentId != 0) prefParent = findPreference(getString(parentId));
                if (prefParent != null) {
                    if (prefParent instanceof PreferenceScreen) {
                        ((PreferenceScreen) prefParent).removePreference(pref);
                    } else if (prefParent instanceof PreferenceCategory) {
                        ((PreferenceCategory) prefParent).removePreference(pref);
                    }

                } else {
                    prefParent = findPreference(getString(R.string.pref_Root_key));
                    if (prefParent != null) {
                        ((PreferenceGroup) prefParent).removePreference(pref);
                    }
                }
            }

        } catch (Exception e) {
            Log.e(TAG, e.getMessage(), e);
            ToastExpander.showDebugMsg(this, StringUtils.getMethodName(3) + ": " + e);
        }
    }

    boolean findPreference(@StringRes int parentId, @StringRes int resId) {

        try {

            Preference pref = findPreference(getString(resId));
            if (pref != null) {
                Preference prefParent = null;
                if (parentId != 0) prefParent = findPreference(getString(parentId));
                if (prefParent != null) {
                    if (prefParent instanceof PreferenceScreen) {
                        return ((PreferenceScreen) prefParent).findPreference(getString(resId)) != null;
                    } else if (prefParent instanceof PreferenceCategory) {
                        return ((PreferenceCategory) prefParent).findPreference(getString(resId)) != null;
                    }

                } else {
                    prefParent = findPreference(getString(R.string.pref_Root_key));
                    if (prefParent != null) return ((PreferenceGroup) prefParent).findPreference(getString(resId)) != null;
                }
            }

        } catch (Exception e) {
            Log.e(TAG, e.getMessage(), e);
            ToastExpander.showDebugMsg(this, StringUtils.getMethodName(3) + ": " + e);
        }
        return false;
    }

    void hideOrAddPreference(boolean condition, @StringRes int parentId, @StringRes int resId, @NonNull Preference prefToAdd, @StringRes int resIdAddAfter) {

        try {

            if (condition) {
                hidePreference(true, parentId, resId);
                return;
            }

            if (parentId == 0) return;
            Preference prefParent = findPreference(getString(parentId));
            if (prefParent == null) return;
            Preference prefPrev = findPreference(getString(resIdAddAfter));
            if (prefPrev == null) return;

            if (!findPreference(parentId, resId)) {
                int order = prefPrev.getOrder() + 1;
                prefToAdd.setOrder(order);

                //Отодвигаем вниз остальные
                if (prefParent instanceof PreferenceScreen) {
                    int countPrefs = ((PreferenceScreen) prefParent).getPreferenceCount();
                    if (countPrefs > order) {
                        for (int i = order; i < countPrefs; i++) {
                            Preference prefToMove = ((PreferenceScreen) prefParent).getPreference(i);
                            if (prefToMove != null) prefToMove.setOrder(i + 1);
                        }
                    }
                    ((PreferenceScreen) prefParent).addPreference(prefToAdd);
                } else if (prefParent instanceof PreferenceCategory) {
                    int countPrefs = ((PreferenceCategory) prefParent).getPreferenceCount();
                    if (countPrefs > order) {
                        for (int i = order; i < countPrefs; i++) {
                            Preference prefToMove = ((PreferenceCategory) prefParent).getPreference(i);
                            if (prefToMove != null) prefToMove.setOrder(i + 1);
                        }
                    }
                    ((PreferenceCategory) prefParent).addPreference(prefToAdd);
                }
            }

        } catch (Exception e) {
            Log.e(TAG, e.getMessage(), e);
            ToastExpander.showDebugMsg(this, StringUtils.getMethodName(3) + ": " + e);
        }
    }

    @Override
    protected void onPause() {

        super.onPause();
        if (getPreferenceScreen() != null)
            getPreferenceScreen().getSharedPreferences().unregisterOnSharedPreferenceChangeListener(this);
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            onBackPressed();
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    public boolean onPreferenceTreeClick(PreferenceScreen preferenceScreen, Preference preference) {

        super.onPreferenceTreeClick(preferenceScreen, preference);

        try {

            String key = preference.getKey();

            if (preference instanceof PreferenceScreen) { //Подуровень

                setUpNestedScreen((PreferenceScreen) preference);

            } else if (getString(R.string.pref_Notifications_NotifyTest_key).equals(key)) { //Тест уведомления 1

                testNotify(1);
                return true;

            } else if (getString(R.string.pref_Notifications2_NotifyTest_key).equals(key)) { //Тест уведомления 2

                testNotify(2);
                return true;

            } else if (getString(R.string.pref_FAQActivity_key).equals(key)) { //FAQ

                Intent intent = new Intent(this, FAQActivity.class);
                try {
                    startActivity(intent);
                } catch (ActivityNotFoundException e) { /**/ }

            } else if (getString(R.string.pref_AboutActivity_key).equals(key)) { //О приложении

                Intent intent = new Intent(this, AboutActivity.class);
                try {
                    startActivity(intent);
                } catch (ActivityNotFoundException e) { /**/ }

            } else if (getString(R.string.pref_Accounts_key).equals(key)) { //Аккаунты

                if (DeviceTools.checkNoContactsAccess(this)) {
                    requestContactsPermission(Constants.MY_PERMISSIONS_REQUEST_READ_CONTACTS);
                    //ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.READ_CONTACTS, Manifest.permission.GET_ACCOUNTS}, Constants.MY_PERMISSIONS_REQUEST_GET_ACCOUNTS);
                    return true;
                }

                selectAccounts();
                return true;

            } else if (getString(R.string.pref_Theme_key).equals(key)) { //Цветовая тема

                selectTheme();
                return true;

            } else if (getString(R.string.pref_Icon_key).equals(key)) { //Иконка приложения

                selectIcon();
                return true;

            } else if (getString(R.string.pref_IconPack_key).equals(key)) { //Силуэты

                selectIconPack();
                return true;

            } else if (getString(R.string.pref_CustomEvents_Anniversary_List_key).equals(key)) { //Список всех годовщин свадеб

                UiTools.showAnniversaryList(this, null, eventsData.preferences_theme.themeDialog);
                return true;

            } else if (getString(R.string.pref_CustomEvents_Birthday_Calendars_key).equals(key)) { //Календари (Дни рождения)

                this.eventTypeForSelect = Constants.EventType_BirthDay;
                if (DeviceTools.checkNoCalendarAccess(this)) {

                    requestCalendarPermission(Constants.MY_PERMISSIONS_REQUEST_READ_CALENDAR);

                } else {

                    selectCalendars(this.eventTypeForSelect);

                }
                return true;

            } else if (getString(R.string.pref_CustomEvents_Other_Calendars_key).equals(key)) { //Календари (Другие события)

                this.eventTypeForSelect = Constants.EventType_Other;

                if (DeviceTools.checkNoCalendarAccess(this)) {

                    requestCalendarPermission(Constants.MY_PERMISSIONS_REQUEST_READ_CALENDAR);

                } else {

                    selectCalendars(this.eventTypeForSelect);
                }

            } else if (getString(R.string.pref_CustomEvents_Holiday_Calendars_key).equals(key)) { //Календари (Праздники)

                this.eventTypeForSelect = Constants.EventType_Holiday;

                if (DeviceTools.checkNoCalendarAccess(this)) {

                    requestCalendarPermission(Constants.MY_PERMISSIONS_REQUEST_READ_CALENDAR);

                } else {

                    selectCalendars(this.eventTypeForSelect);
                }

            } else if (getString(R.string.pref_CustomEvents_MultiType_Calendars_key).equals(key)) { //Календари (Разные события)

                this.eventTypeForSelect = Constants.Type_MultiEvent;

                if (DeviceTools.checkNoCalendarAccess(this)) {

                    requestCalendarPermission(Constants.MY_PERMISSIONS_REQUEST_READ_CALENDAR);

                } else {

                    selectCalendars(this.eventTypeForSelect);
                }

            } else if (getString(R.string.pref_CustomEvents_Birthday_Calendars_Rules_key).equals(key)) {

                editRules();
                return true;

            } else if (getString(R.string.pref_Help_BatteryOptimization_key).equals(key)) {

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    Intent intent = new Intent();
                    intent.setAction(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS);
                    try {
                        startActivity(intent);
                    } catch (ActivityNotFoundException e) { /**/ }
                }

            } else if (getString(R.string.pref_Help_NotificationsAccess_key).equals(key)) {

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    Intent intent =  new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS);
                    intent.putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName());

                    try {
                        startActivity(intent);
                    } catch (ActivityNotFoundException e) {
                        startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse(Constants.URI_PACKAGE + this.getPackageName())));
                    }
                } else {
                    startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse(Constants.URI_PACKAGE + this.getPackageName())));
                }

            } else if (getString(R.string.pref_Help_ExactAlarmsAccess_key).equals(key)) {

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    try {
                        startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse(Constants.URI_PACKAGE + getPackageName())));
                    } catch (ActivityNotFoundException e) { /**/ }
                }

            } else if (getString(R.string.pref_Help_ContactsAccess_key).equals(key)) {

                requestContactsPermission(Constants.MY_PERMISSIONS_REQUEST_READ_CONTACTS_2);

            } else if (getString(R.string.pref_Help_CalendarAccess_key).equals(key)) {

                requestCalendarPermission(Constants.MY_PERMISSIONS_REQUEST_READ_CALENDAR_2);

            } else if (getString(R.string.pref_CustomEvents_Birthday_LocalFiles_key).equals(key)) {

                if (eventsData.preferences_Birthday_files != null) {
                    filesList = new HashSet<>(eventsData.preferences_Birthday_files);
                } else {
                    filesList = new HashSet<>();
                }
                this.eventTypeForSelect = Constants.EventType_BirthDay;
                selectFiles(this.eventTypeForSelect);
                return true;

            } else if (getString(R.string.pref_CustomEvents_Other_LocalFiles_key).equals(key)) {

                if (eventsData.preferences_OtherEvent_files != null) {
                    filesList = new HashSet<>(eventsData.preferences_OtherEvent_files);
                } else {
                    filesList = new HashSet<>();
                }
                this.eventTypeForSelect = Constants.EventType_Other;
                selectFiles(this.eventTypeForSelect);
                return true;

            } else if (getString(R.string.pref_CustomEvents_Holiday_LocalFiles_key).equals(key)) {

                if (eventsData.preferences_HolidayEvent_files != null) {
                    filesList = new HashSet<>(eventsData.preferences_HolidayEvent_files);
                } else {
                    filesList = new HashSet<>();
                }
                this.eventTypeForSelect = Constants.EventType_Holiday;
                selectFiles(this.eventTypeForSelect);
                return true;

            } else if (getString(R.string.pref_CustomEvents_Fact_LocalFiles_key).equals(key)) {

                if (eventsData.preferences_FactEvent_files != null) {
                    filesList = new HashSet<>(eventsData.preferences_FactEvent_files);
                } else {
                    filesList = new HashSet<>();
                }
                this.eventTypeForSelect = Constants.EventType_Fact;
                selectFiles(this.eventTypeForSelect);
                return true;

            } else if (getString(R.string.pref_CustomEvents_MultiType_LocalFiles_key).equals(key)) {

                if (eventsData.preferences_MultiType_files != null) {
                    filesList = new HashSet<>(eventsData.preferences_MultiType_files);
                } else {
                    filesList = new HashSet<>();
                }
                this.eventTypeForSelect = Constants.Type_MultiEvent;
                selectFiles(this.eventTypeForSelect);
                return true;

            } else if (getString(R.string.pref_Notifications_Ringtone_key).equals(key)) {

                selectRingtone(1, eventsData.preferences_notifications_ringtone);
                return true;

            } else if (getString(R.string.pref_Notifications2_Ringtone_key).equals(key)) {

                selectRingtone(2, eventsData.preferences_notifications2_ringtone);
                return true;

            } else if (getString(R.string.pref_Notifications_AlarmHour_key).equals(key)) {

                selectAlarmTime(1,
                        eventsData.preferences_notifications_alarm_hour,
                        eventsData.preferences_notifications_alarm_minute);
                return true;

            } else if (getString(R.string.pref_Notifications2_AlarmHour_key).equals(key)) {

                selectAlarmTime(2,
                        eventsData.preferences_notifications2_alarm_hour,
                        eventsData.preferences_notifications2_alarm_minute);
                return true;

            } else if (getString(R.string.pref_List_FontMagnify_key).equals(key)) {

                selectFontMagnify();
                return true;

            } else if (getString(R.string.pref_Tools_Preferences_Show_key).equals(key)) {

                showPreferences();
                return true;

            } else if (getString(R.string.pref_Tools_Preferences_Export_key).equals(key)) {

                exportPreferences(null);
                return true;

            } else if (getString(R.string.pref_Tools_Preferences_Import_key).equals(key)) {

                importPreferences(ImportStage.selectFile, null);
                return true;

            } else if (getString(R.string.pref_Tools_LocalEvents_Show_key).equals(key)) {

                showLocalEvents();
                return true;

            } else if (getString(R.string.pref_Tools_LocalEvents_Export_key).equals(key)) {

                exportLocalEvents(null);
                return true;

            } else if (getString(R.string.pref_Tools_LocalEvents_Import_key).equals(key)) {

                importLocalEvents(ImportStage.selectFile, null);
                return true;

            } else if (getString(R.string.pref_Tools_LocalEvents_Clear_key).equals(key)) {

                clearLocalEvents();
                return true;

            } else if (getString(R.string.pref_Tools_Events_Import_key).equals(key)) {

                Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                intent.setType("*/*");
                intent.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{
                        "text/plain",
                        "text/calendar",
                        "text/vcard",
                        "text/x-vcard"});
                try {
                    startActivityForResult(intent, Constants.RESULT_PICK_FILE_FOR_IMPORT_EVENTS);
                } catch (ActivityNotFoundException e) { /**/ }
                return true;

            } else if (getString(R.string.pref_Holidays_key).equals(key)) {

                selectEmbeddedPacks(eventsData.preferences_HolidayEvent_ids, Constants.STRING_TYPE_HOLIDAY,
                        Constants.eventSourceHolidayPrefix, R.string.pref_CustomEvents_Holiday_Public_Labels_title, R.drawable.ic_event_holiday);
                return true;

            } else if (getString(R.string.pref_Other_Holidays_key).equals(key)) {

                selectEmbeddedPacks(eventsData.preferences_HolidayEvent_Other_ids, Constants.STRING_TYPE_OTHER_HOLIDAY,
                        Constants.eventSourceHolidayPrefix, R.string.pref_CustomEvents_Holiday_Other_Labels_title, R.drawable.ic_event_holiday);
                return true;

            } else if (getString(R.string.pref_CustomEvents_Other_Embedded_key).equals(key)) {

                selectEmbeddedPacks(eventsData.preferences_OtherEvent_ids, Constants.STRING_TYPE_OTHER_EVENT,
                        Constants.eventSourceOtherEventPrefix, R.string.pref_CustomEvents_Other_Embedded_title, R.drawable.ic_event_other);
                return true;

            } else if (getString(R.string.pref_Facts_key).equals(key)) {

                selectFacts();
                return true;

            } else if (getString(R.string.pref_List_EventSources_key).equals(key) || getString(R.string.pref_Notifications_EventSources_key).equals(key)
                    || getString(R.string.pref_Notifications2_EventSources_key).equals(key) || getString(R.string.pref_Quiz_EventSources_key).equals(key)) {

                selectEventSources(key);
                return true;

            } else if (getString(R.string.pref_Help_CalendarSync_key).equals(key)) {

                syncCalendars();
                return true;

            } else if (getString(R.string.pref_List_QuickAction_key).equals(key)) {

                selectQuickAction();
                return true;

            } else if (getString(R.string.pref_Widgets_AddWidget_key).equals(key)) {

                selectWidgetToAdd();
                return true;

            } else if (getString(R.string.pref_Quiz_Questions_key).equals(key)) {

                eventsData.selectQuizQuestions(this, this::setSummaryForQuizQuestions);
                return true;

            } else if (getString(R.string.pref_List_EventInfo_Config_key).equals(key)) {

                Intent intent = new Intent(this, EventDisplayConfigActivity.class);
                try {
                    startActivity(intent);
                } catch (ActivityNotFoundException e) { /**/ }
                return true;
            }

        } catch (Exception e) {
            Log.e(TAG, e.getMessage(), e);
            ToastExpander.showDebugMsg(this, StringUtils.getMethodName(3) + ": " + e);
        }

        return false;
    }

    private void selectWidgetToAdd() {
        try {

            List<String> widgetTitles = new ArrayList<>();
            List<Integer> widgetIcons = new ArrayList<>();
            List<Class<?>> widgetClasses = new ArrayList<>();

            widgetTitles.add(getString(R.string.appwidget_desc_1));
            widgetIcons.add(R.drawable.preview_widget2x2);
            widgetClasses.add(Widget2x2.class);

            widgetTitles.add(getString(R.string.appwidget_desc_Calendar));
            widgetIcons.add(R.drawable.preview_widget_calendar);
            widgetClasses.add(WidgetCalendar.class);

            widgetTitles.add(getString(R.string.appwidget_desc_5));
            widgetIcons.add(R.drawable.preview_widget4x1bc);
            widgetClasses.add(Widget4x1.class);

            widgetTitles.add(getString(R.string.appwidget_desc_1_7));
            widgetIcons.add(R.drawable.preview_widget5x1);
            widgetClasses.add(Widget5x1.class);

            widgetTitles.add(getString(R.string.appwidget_desc_List));
            widgetIcons.add(R.drawable.preview_widget_list);
            widgetClasses.add(WidgetList.class);

            widgetTitles.add(getString(R.string.appwidget_desc_PhotoList));
            widgetIcons.add(R.drawable.preview_widget_photo_list);
            widgetClasses.add(WidgetPhotoList.class);

            ListAdapter adapter = new ImageSelectAdapter(this, widgetTitles, widgetIcons, ImageSelectAdapter.Scale.NO_SCALE, ta);

            AlertDialog.Builder builder = new AlertDialog.Builder(new ContextThemeWrapper(this, ContactsEvents.getInstance().preferences_theme.themeDialog))
                    .setTitle(R.string.pref_Widgets_title)
                    .setAdapter(adapter, null)
                    .setNegativeButton(R.string.button_cancel, (dialog, which) -> dialog.cancel())
                    .setCancelable(true);

            AlertDialog alertToShow = builder.create();

            ListView listView = alertToShow.getListView();
            listView.setItemsCanFocus(false);
            listView.setChoiceMode(ListView.CHOICE_MODE_SINGLE);
            List<String> packIds = new ArrayList<>(Arrays.asList(getResources().getStringArray(R.array.pref_IconPack_values)));

            listView.setOnItemClickListener((parent, view, position, id) -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    AppWidgetManager appWidgetManager = getSystemService(AppWidgetManager.class);
                    ComponentName widgetProvider = new ComponentName(this, widgetClasses.get(position));
                    if (appWidgetManager.isRequestPinAppWidgetSupported()) {
                        Intent pinnedWidgetCallbackIntent = new Intent(this, WidgetPinnedReceiver.class);
                        PendingIntent successCallback = PendingIntent.getBroadcast(this, 0,
                                pinnedWidgetCallbackIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
                        appWidgetManager.requestPinAppWidget(widgetProvider, null, successCallback);
                    }
                    alertToShow.dismiss();
                }
            });

            alertToShow.setOnShowListener(arg0 -> {
                alertToShow.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(ta.getColor(R.styleable.Theme_dialogButtonColor, 0));
                listView.setItemChecked(packIds.indexOf(String.valueOf(eventsData.getPreferences_IconPackNumber())), true);
            });

            alertToShow.requestWindowFeature(Window.FEATURE_NO_TITLE);
            alertToShow.show();

        } catch (Exception e) {
            Log.e(TAG, e.getMessage(), e);
            ToastExpander.showDebugMsg(this, StringUtils.getMethodName(3) + ": " + e);
        }
    }

    @SuppressLint("DiscouragedApi")
    private void selectFacts() {
        try {

            //Предустановленные факты
            final List<String> eventSourcesIds = new ArrayList<>();
            final List<String> eventSourcesTitles = new ArrayList<>();
            int eventsPackCount = 1;
            int packId = getResources().getIdentifier(Constants.STRING_TYPE_FACT + eventsPackCount, Constants.RES_TYPE_STRING_ARRAY, getPackageName());
            while (packId > 0) {
                try {
                    String[] eventsPack = getResources().getStringArray(packId);

                    eventSourcesIds.add(StringUtils.getHash(Constants.eventSourceFactPrefix + eventsPack[0]));
                    eventSourcesTitles.add(eventsPack[0]);

                } catch (Resources.NotFoundException ignored) { /**/ }

                eventsPackCount++;
                packId = getResources().getIdentifier(Constants.STRING_TYPE_FACT + eventsPackCount, Constants.RES_TYPE_STRING_ARRAY, getPackageName());
            }

            ArrayList<Boolean> eventSelected = new ArrayList<>();

            Set<String> preferences_facts = eventsData.preferences_FactEvent_ids;
            boolean[] sel = new boolean[eventSourcesIds.size()];
            int ind = 0;
            for (String eventId: eventSourcesIds) {
                sel[ind] = preferences_facts.contains(eventId);
                eventSelected.add(sel[ind]);
                ind++;
            }

            AlertDialog.Builder builder = new AlertDialog.Builder(new ContextThemeWrapper(this, ContactsEvents.getInstance().preferences_theme.themeDialog))
                    .setTitle(R.string.pref_CustomEvents_Fact_Bundled_Labels_title)
                    .setIcon(R.drawable.ic_event_fact)
                    .setMultiChoiceItems(eventSourcesTitles.toArray(new CharSequence[0]), sel, (dialog, which, isChecked) -> eventSelected.set(which, isChecked))
                    .setPositiveButton(R.string.button_ok, (dialog, which) -> {

                        Set<String> toStore = new HashSet<>();
                        for (int i = 0; i < eventSelected.size(); i++) {
                            if (eventSelected.get(i)) toStore.add(eventSourcesIds.get(i));
                        }

                        eventsData.preferences_FactEvent_ids = toStore;
                        eventsData.savePreferences();
                        eventsData.clearDaysTypesAndInfo();

                        setSummaryForEmbeddedSources();

                        dialog.cancel();
                    })
                    .setNegativeButton(R.string.button_cancel, (dialog, which) -> dialog.cancel())
                    .setCancelable(true);

            AlertDialog alertToShow = builder.create();

            alertToShow.setOnShowListener(arg0 -> {
                alertToShow.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(ta.getColor(R.styleable.Theme_dialogButtonColor, 0));
                alertToShow.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(ta.getColor(R.styleable.Theme_dialogButtonColor, 0));
            });

            alertToShow.requestWindowFeature(Window.FEATURE_NO_TITLE);
            alertToShow.show();

        } catch (Exception e) {
            Log.e(TAG, e.getMessage(), e);
            ToastExpander.showDebugMsg(this, StringUtils.getMethodName(3) + ": " + e);
        }
    }

    /** Диалог выбора встроенного массива событий в ресурсах
     * @param preferences Настройка, куда сохранять выбор
     * @param packPrefix Префикс массива событий в ресурсах
     * @param eventIdHashPrefix Префикс ID для hash
     * @param dialogTitleResId Заголовок диалога
     * @param dialogIcon Иконка диалога
     */
    @SuppressLint("DiscouragedApi")
    private void selectEmbeddedPacks(@NonNull Set<String> preferences, @NonNull String packPrefix, @NonNull String eventIdHashPrefix, @StringRes int dialogTitleResId, @DrawableRes int dialogIcon) {
        try {

            //Справочники праздников и выходных
            final List<String> eventSourcesIds = new ArrayList<>();
            final List<String> eventSourcesTitles = new ArrayList<>();
            int eventsPackCount = 1;
            int packId = getResources().getIdentifier(packPrefix + eventsPackCount, Constants.RES_TYPE_STRING_ARRAY, getPackageName());
            while (packId > 0) {
                try {
                    String[] eventsPack = getResources().getStringArray(packId);

                    eventSourcesIds.add(StringUtils.getHash(eventIdHashPrefix + eventsPack[0]));
                    eventSourcesTitles.add(eventsPack[0]);

                } catch (Resources.NotFoundException ignored) { /**/ }

                eventsPackCount++;
                packId = getResources().getIdentifier(packPrefix + eventsPackCount, Constants.RES_TYPE_STRING_ARRAY, getPackageName());
            }

            ArrayList<Boolean> eventSelected = new ArrayList<>();

            boolean[] sel = new boolean[eventSourcesIds.size()];
            int ind = 0;
            for (String eventId: eventSourcesIds) {
                sel[ind] = preferences.contains(eventId);
                eventSelected.add(sel[ind]);
                ind++;
            }

            AlertDialog.Builder builder = new AlertDialog.Builder(new ContextThemeWrapper(this, ContactsEvents.getInstance().preferences_theme.themeDialog))
                    .setTitle(dialogTitleResId)
                    .setIcon(dialogIcon)
                    .setMultiChoiceItems(eventSourcesTitles.toArray(new CharSequence[0]), sel, (dialog, which, isChecked) -> eventSelected.set(which, isChecked))
                    .setPositiveButton(R.string.button_ok, (dialog, which) -> {

                        Set<String> toStore = new HashSet<>();
                        for (int i = 0; i < eventSelected.size(); i++) {
                            if (eventSelected.get(i)) toStore.add(eventSourcesIds.get(i));
                        }

                        preferences.clear();
                        preferences.addAll(toStore);
                        eventsData.savePreferences();
                        eventsData.clearDaysTypesAndInfo();

                        setSummaryForEmbeddedSources();

                        dialog.cancel();
                    })
                    .setNegativeButton(R.string.button_cancel, (dialog, which) -> dialog.cancel())
                    .setCancelable(true);

            AlertDialog alertToShow = builder.create();

            alertToShow.setOnShowListener(arg0 -> {
                alertToShow.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(ta.getColor(R.styleable.Theme_dialogButtonColor, 0));
                alertToShow.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(ta.getColor(R.styleable.Theme_dialogButtonColor, 0));
            });

            alertToShow.requestWindowFeature(Window.FEATURE_NO_TITLE);
            alertToShow.show();

        } catch (Exception e) {
            Log.e(TAG, e.getMessage(), e);
            ToastExpander.showDebugMsg(this, StringUtils.getMethodName(3) + ": " + e);
        }
    }

    @Override
    public void onStart() {
        try {
            super.onStart();
            if (eventsData != null) {
                eventsData.isUIOpen = true;
                eventsData.coordinator = this.findViewById(R.id.coordinator);
            }

        } catch (Exception e) {
            Log.e(TAG, e.getMessage(), e);
            ToastExpander.showDebugMsg(this, StringUtils.getMethodName(3) + ": " + e);
        }
    }

    @Override
    public void onStop() {

        try {
            //удаляем временный канал оповещений
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !testChannelId.isEmpty()) {
                NotificationManager notificationManager = getSystemService(NotificationManager.class);
                if (notificationManager != null && notificationManager.getNotificationChannel(testChannelId) != null) {
                    notificationManager.deleteNotificationChannel(testChannelId);
                }
            }
            getPreferenceScreen().getSharedPreferences().unregisterOnSharedPreferenceChangeListener(this);

            if (eventsData != null) {
                eventsData.isUIOpen = false;
                eventsData.coordinator = null;
            }
            ToastExpander.getInstance().dismissSnackBar();

        } catch (Exception e) {
            Log.e(TAG, e.getMessage(), e);
            ToastExpander.showDebugMsg(this, StringUtils.getMethodName(3) + ": " + e);
        } finally {
            super.onStop();
        }

    }

    @Override
    public void applyOverrideConfiguration(@Nullable Configuration overrideConfiguration) {
        //https://stackoverflow.com/questions/57973627/configuration-setlocalelocale-doesnt-work-with-appcompatdelegate-setdefaultni
        if (overrideConfiguration != null) {
            int uiMode = overrideConfiguration.uiMode;
            overrideConfiguration.setTo(getBaseContext().getResources().getConfiguration());
            overrideConfiguration.uiMode = uiMode;
        }
        super.applyOverrideConfiguration(overrideConfiguration);
    }

    @Override
    public void onSharedPreferenceChanged(SharedPreferences sharedPreferences, String key) {

        if (skipSharedPreferenceChangedEvent) return;
        try {
            ContactsEvents eventsData = ContactsEvents.getInstance();
            eventsData.statLastPausedForOtherActivity = 0;
            eventsData.getPreferences();
            eventsData.needUpdateEventList = true;

            if (getString(R.string.pref_Language_key).equals(key) || getString(R.string.pref_MenuStyle_key).equals(key)) {

                //https://stackoverflow.com/questions/2486934/programmatically-relaunch-recreate-an-activity
                //не доверяйте this.recreate(), если в настройках несколько вложенных PreferenceScreen!
                eventsData.initLanguage(this);
                Intent intent = getIntent();
                finish();
                startActivity(intent);

            } else {
                if (getString(R.string.pref_Help_Debug_On_key).equals(key)) {

                    if (!eventsData.preferences_debug_on) {
                        updateVisibility();
                    } else {
                        Intent intent = getIntent();
                        finish();
                        startActivity(intent);
                    }

                } else if (getString(R.string.pref_Theme_key).equals(key)) {

                    this.setTheme(eventsData.preferences_theme.themeMain);
                    Intent intent = getIntent();
                    finish();
                    startActivity(intent);
                    //todo: созданные программно настройки не подхватывают стиль

                } else if (getString(R.string.pref_CustomEvents_Custom1_Caption_key).equals(key) ||
                        getString(R.string.pref_CustomEvents_Custom2_Caption_key).equals(key) ||
                        getString(R.string.pref_CustomEvents_Custom3_Caption_key).equals(key) ||
                        getString(R.string.pref_CustomEvents_Custom4_Caption_key).equals(key) ||
                        getString(R.string.pref_CustomEvents_Custom5_Caption_key).equals(key)) {

                    updateTitles();
                    updateVisibility();

                } else if (getString(R.string.pref_Notifications_Days_key).equals(key) || getString(R.string.pref_Notifications2_Days_key).equals(key)) {

                    if (!eventsData.preferences_notifications_days.isEmpty() || !eventsData.preferences_notifications2_days.isEmpty()) {
                        //Уведомления выключены
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !NotificationManagerCompat.from(this).areNotificationsEnabled()) {

                            //https://stackoverflow.com/questions/32366649/any-way-to-link-to-the-android-notification-settings-for-my-app
                            Intent intent = new Intent();
                            intent.setAction(Settings.ACTION_APP_NOTIFICATION_SETTINGS);
                            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);

                            //for Android 5-7
                            intent.putExtra(Constants.APP_PACKAGE, getPackageName());
                            intent.putExtra(Constants.APP_UID, getApplicationInfo().uid);

                            // for Android 8 and above
                            intent.putExtra("android.provider.extra.APP_PACKAGE", getPackageName());

                            try {
                                startActivity(intent);
                            } catch (ActivityNotFoundException e) { /**/ }
                        }
                        //Нет доступа на отправку уведомлений
                        checkAndRequestNotificationAccess(eventsData);
                    }

                    if (eventsData.preferences_menustyle_compact) {
                        updateVisibility();
                    } else {
                        //todo: даже если просто поменялся список дней, то всё равно происходит полное переоткрытие настроек, что неудобно
                        Intent intent = getIntent();
                        finish();
                        startActivity(intent);
                    }

                } else if (getString(R.string.pref_CustomEvents_Birthday_Calendars_key).equals(key)
                        || getString(R.string.pref_CustomEvents_MultiType_Calendars_key).equals(key)
                        || getString(R.string.pref_Notifications_Events_key).equals(key)
                        || getString(R.string.pref_Notifications2_Events_key).equals(key)) {

                    updateVisibility();

                }
            }
        } catch (Exception e) {
            Log.e(TAG, e.getMessage(), e);
            ToastExpander.showDebugMsg(this, StringUtils.getMethodName(3) + ": " + e);
        }

    }

    private void checkAndRequestNotificationAccess(ContactsEvents eventsData) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (DeviceTools.checkNoNotificationAccess(this)) {
                String[] permissions;
                if (!DeviceTools.checkCanExactAlarm(this)) {
                    permissions = new String[]{Manifest.permission.POST_NOTIFICATIONS, Manifest.permission.SCHEDULE_EXACT_ALARM};
                } else {
                    permissions = new String[]{Manifest.permission.POST_NOTIFICATIONS};
                }
                ActivityCompat.requestPermissions(this, permissions, Constants.MY_PERMISSIONS_REQUEST_POST_NOTIFICATIONS);

            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE
                    && !DeviceTools.checkCanExactAlarm(eventsData.getContext()) && !DeviceTools.checkNoBatteryOptimization(eventsData.getContext())) {

                //https://www.esper.io/blog/android-13-exact-alarm-api-restrictions
                //https://stackoverflow.com/questions/77283995/schedule-exact-alarm-permission-not-granted-and-not-working
                //https://stackoverflow.com/questions/70304940/android-12-redirect-to-alarms-reminders-settings-not-working

                try {
                    startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse(Constants.URI_PACKAGE + getPackageName())));
                } catch (ActivityNotFoundException e) { /**/ }
            }
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode,
                                           @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (permissions.length == 0 || grantResults.length == 0) return;

        // Уведомления обрабатываем отдельно, чтобы не ломать логику с SCHEDULE_EXACT_ALARM
        if (requestCode == Constants.MY_PERMISSIONS_REQUEST_POST_NOTIFICATIONS) {
            boolean postNotificationsGranted = true;

            for (int i = 0; i < permissions.length && i < grantResults.length; i++) {
                if (Manifest.permission.POST_NOTIFICATIONS.equals(permissions[i])) {
                    postNotificationsGranted = grantResults[i] == PackageManager.PERMISSION_GRANTED;
                    break;
                }
            }

            if (postNotificationsGranted && eventsData != null) {
                eventsData.initNotifications();
            }

            return;
        }

        boolean allRequestedGranted = true;

        for (int result : grantResults) {
            if (result != PackageManager.PERMISSION_GRANTED) {
                allRequestedGranted = false;
                break;
            }
        }

        if (!allRequestedGranted) {
            handlePermissionDenied(requestCode, permissions, grantResults);
            return;
        }

        // Дополнительная проверка, что действительно выданы все нужные разрешения
        if (isContactsRequestCode(requestCode)) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS)
                    != PackageManager.PERMISSION_GRANTED
                    || ContextCompat.checkSelfPermission(this, Manifest.permission.GET_ACCOUNTS)
                    != PackageManager.PERMISSION_GRANTED) {
                return;
            }
        }

        if (isCalendarRequestCode(requestCode)) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CALENDAR)
                    != PackageManager.PERMISSION_GRANTED) {
                return;
            }
        }

        handlePermissionGranted(requestCode);
    }

    private boolean isContactsRequestCode(int requestCode) {
        return requestCode == Constants.MY_PERMISSIONS_REQUEST_GET_ACCOUNTS
                || requestCode == Constants.MY_PERMISSIONS_REQUEST_READ_CONTACTS
                || requestCode == Constants.MY_PERMISSIONS_REQUEST_READ_CONTACTS_2;
    }

    private boolean isCalendarRequestCode(int requestCode) {
        return requestCode == Constants.MY_PERMISSIONS_REQUEST_READ_CALENDAR
                || requestCode == Constants.MY_PERMISSIONS_REQUEST_READ_CALENDAR_2;
    }

    private boolean isContactsPermission(@NonNull String permission) {
        return Manifest.permission.READ_CONTACTS.equals(permission)
                || Manifest.permission.GET_ACCOUNTS.equals(permission);
    }

    private void handlePermissionDenied(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        boolean contactsRequest = isContactsRequestCode(requestCode);
        boolean calendarRequest = isCalendarRequestCode(requestCode);

        if (!contactsRequest && !calendarRequest) return;

        if (contactsRequest) {
            ToastExpander.showMsg(this, getString(R.string.msg_no_access_contacts_hint));
        } else {
            ToastExpander.showMsg(this, getString(R.string.msg_no_access_calendar_hint));
        }

        boolean needOpenSettings = false;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            for (int i = 0; i < permissions.length && i < grantResults.length; i++) {
                if (grantResults[i] != PackageManager.PERMISSION_GRANTED) {
                    String permission = permissions[i];

                    boolean relevantPermission =
                            (contactsRequest && isContactsPermission(permission))
                                    || (calendarRequest && Manifest.permission.READ_CALENDAR.equals(permission));

                    if (relevantPermission
                            && !shouldShowRequestPermissionRationale(permission)) {
                        needOpenSettings = true;
                        break;
                    }
                }
            }
        } else {
            needOpenSettings = true;
        }
        if (needOpenSettings) {
            openApplicationDetailsSettings();
        }
    }

    private void setUpNestedScreen(@NonNull PreferenceScreen preferenceScreen) {

        try {
            //Добавляем тулбар
            //https://code.i-harness.com/en/q/1cfc0dc

            Dialog dialog = preferenceScreen.getDialog();
            ListView list = dialog.findViewById(android.R.id.list);
            Toolbar bar;

            int barColor = ta.getColor(R.styleable.Theme_windowStatusbarColor, 0);
            boolean isLightColor = (Color.red(barColor) > 200 && Color.green(barColor) > 200 && Color.blue(barColor) > 200);

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA) {

                ViewGroup.MarginLayoutParams marginParams = (ViewGroup.MarginLayoutParams) list.getLayoutParams();
                marginParams.setMargins(0, this.statusBarInsets.top + ImageUtils.Dip2Px(getResources(), 48), 0, this.statusBarInsets.bottom);
                ViewGroup root = (ViewGroup) list.getParent();
                bar = (Toolbar) LayoutInflater.from(this).inflate(R.layout.settings_toolbar, root, false);

                ViewGroup.MarginLayoutParams marginBar = (ViewGroup.MarginLayoutParams) bar.getLayoutParams();
                marginBar.setMargins(0, this.statusBarInsets.top, 0, 0);
                bar.setBackgroundColor(ta.getColor(R.styleable.Theme_colorPrimary, ContextCompat.getColor(this, R.color.white)));
                bar.setTitleTextColor(ta.getColor(R.styleable.Theme_windowTitleTextColor, ContextCompat.getColor(this, R.color.black)));

                //Разделитель
                LinearLayout barWrapper = new LinearLayout(this);
                barWrapper.setOrientation(LinearLayout.VERTICAL);
                barWrapper.setLayoutParams(new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

                // Переносим bar в обёртку
                ViewGroup barParent = (ViewGroup) bar.getParent();
                if (barParent != null) barParent.removeView(bar);
                barWrapper.addView(bar);

                // Добавляем разделитель в обёртку
                View divider = new View(this);
                int dividerHeight = (int) (1 * displayMetrics.density);
                divider.setLayoutParams(new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dividerHeight));
                divider.setBackgroundColor(ta.getColor(R.styleable.Theme_listDividerColor,
                        ContextCompat.getColor(this, R.color.light_gray_transp)));
                barWrapper.addView(divider);

                // Добавляем обёртку в root на место bar (позиция 0)
                if (root instanceof LinearLayout) {
                    // В старых версиях root - это LinearLayout.
                    // Добавляем в начало (индекс 0), чтобы быть выше списка.
                    root.addView(barWrapper, 0);
                } else {
                    // В Android 16 (и многих других новых) root - это FrameLayout.
                    // Добавление в конец (без индекса) гарантирует, что обертка будет
                    // иметь высший Z-order (рисоваться ПОВЕРХ списка), а topMargin
                    // прижмет её к самому верху, ровно в свободное пространство над списком.
                    root.addView(barWrapper);
                }

                bar.setTitle(preferenceScreen.getTitle());
                bar.setNavigationOnClickListener(v -> dialog.dismiss());
                root.setBackgroundColor(ta.getColor(R.styleable.Theme_colorPrimary, ContextCompat.getColor(this, R.color.white)));
                list.setBackgroundColor(ta.getColor(R.styleable.Theme_backgroundColor, ContextCompat.getColor(this, R.color.white)));

            } else if (Build.VERSION.SDK_INT > Build.VERSION_CODES.M) { //Для Android > 6

                ViewGroup.MarginLayoutParams marginParams = (ViewGroup.MarginLayoutParams) list.getLayoutParams();
                marginParams.setMargins(0, (int) (48 * displayMetrics.density + 0.5f), 0, 0);
                list.setPadding(0, (int) (10 * displayMetrics.density + 0.5f), 0, 0);
                ViewGroup root = (ViewGroup) list.getParent();
                bar = (Toolbar) LayoutInflater.from(this).inflate(R.layout.settings_toolbar, root, false);
                bar.setBackgroundColor(ta.getColor(R.styleable.Theme_colorPrimary, ContextCompat.getColor(this, R.color.white)));
                bar.setTitleTextColor(ta.getColor(R.styleable.Theme_windowTitleTextColor, ContextCompat.getColor(this, R.color.black)));

                //Разделитель
                LinearLayout barWrapper = new LinearLayout(this);
                barWrapper.setOrientation(LinearLayout.VERTICAL);
                barWrapper.setLayoutParams(new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

                // Переносим bar в обёртку
                ViewGroup barParent = (ViewGroup) bar.getParent();
                if (barParent != null) barParent.removeView(bar);
                barWrapper.addView(bar);

                // Добавляем разделитель в обёртку
                View divider = new View(this);
                int dividerHeight = (int) (1 * displayMetrics.density);
                divider.setLayoutParams(new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dividerHeight));
                divider.setBackgroundColor(ta.getColor(R.styleable.Theme_listDividerColor,
                        ContextCompat.getColor(this, R.color.light_gray_transp)));
                barWrapper.addView(divider);

                if (root instanceof LinearLayout) {
                    root.addView(barWrapper, 0);
                } else {
                    root.addView(barWrapper);
                }

                bar.setTitle(preferenceScreen.getTitle());
                bar.setNavigationOnClickListener(v -> dialog.dismiss());
                root.setBackgroundColor(ta.getColor(R.styleable.Theme_backgroundColor, ContextCompat.getColor(this, R.color.white)));

            } else { //Для Android <= 6

                list.setPadding(0, (int) (10 * displayMetrics.density + 0.5f), 0, 0);
                LinearLayout root = (LinearLayout) list.getParent();
                bar = (Toolbar) LayoutInflater.from(this).inflate(R.layout.settings_toolbar, root, false);
                root.addView(bar, 0); // insert at top

                //Разделитель
                if (isLightColor) {
                    View divider = new View(this);
                    int dividerHeight = (int) (1 * displayMetrics.density);
                    ViewGroup.LayoutParams dividerParams = new ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT, dividerHeight);
                    divider.setLayoutParams(dividerParams);
                    divider.setBackgroundColor(ta.getColor(R.styleable.Theme_listDividerColor, ContextCompat.getColor(this, R.color.light_gray_transp)));
                    root.addView(divider, 1);
                }

                bar.setTitle(preferenceScreen.getTitle());
                bar.setNavigationOnClickListener(v -> dialog.dismiss());
                root.setBackgroundColor(ta.getColor(R.styleable.Theme_backgroundColor, ContextCompat.getColor(this, R.color.white)));

                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M && isLightColor) {
                    barColor = ContextCompat.getColor(this, R.color.black);
                    bar.setTitleTextColor(barColor);
                    Window dialogWindow = dialog.getWindow();
                    if (dialogWindow != null) {
                        // На API 21 обязательно нужно явно разрешить окну рисовать фоны системных баров
                        dialogWindow.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
                        dialogWindow.setStatusBarColor(barColor);
                        dialogWindow.setNavigationBarColor(barColor);
                    }
                }
            }

            // Устанавливаем иконку "назад" с цветом заголовка текущей темы
            bar.setNavigationIcon(backIcon);

            bar.setNavigationOnClickListener(v -> dialog.dismiss());

            list.setDivider(new ColorDrawable(ta.getColor(R.styleable.Theme_listDividerColor, ContextCompat.getColor(this, R.color.light_gray_transp))));
            list.setDividerHeight((int) (1 * displayMetrics.density));

            if (preferenceScreen.getKey().equals(getString(R.string.pref_CustomEvents_key))) {
                if (eventsData.isContextHelpAvailable()) {
                    bar.setPopupTheme(eventsData.preferences_theme.themePopup);
                    bar.inflateMenu(R.menu.menu_settings);
                    bar.setOnMenuItemClickListener(item -> {
                        if (item.getItemId() == R.id.menu_help_events_calendar) {

                            Intent intent = new Intent(this, FAQActivity.class);
                            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_MULTIPLE_TASK);
                            intent.putExtra(Constants.EXTRA_ANCHOR, getString(R.string.faq_anchor_events_calendar));
                            try {
                                startActivity(intent);
                            } catch (ActivityNotFoundException e) { /**/ }

                        } else if (item.getItemId() == R.id.menu_help_events_files) {

                            Intent intent = new Intent(this, FAQActivity.class);
                            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_MULTIPLE_TASK);
                            intent.putExtra(Constants.EXTRA_ANCHOR, getString(R.string.faq_anchor_events_files));
                            try {
                                startActivity(intent);
                            } catch (ActivityNotFoundException e) { /**/ }

                        } else if (item.getItemId() == R.id.menu_help_events_facts) {

                            Intent intent = new Intent(this, FAQActivity.class);
                            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_MULTIPLE_TASK);
                            intent.putExtra(Constants.EXTRA_ANCHOR, getString(R.string.faq_anchor_events_facts));
                            try {
                                startActivity(intent);
                            } catch (ActivityNotFoundException e) { /**/ }

                        }
                        return false;
                    });
                }
            }

        } catch (Exception e) {
            Log.e(TAG, e.getMessage(), e);
            ToastExpander.showDebugMsg(this, StringUtils.getMethodName(3) + ": " + e);
        }

    }

    private void testNotify(int queueNumber) {
        ContactsEvents eventsData = ContactsEvents.getInstance();
        eventsData.getPreferences(); //перечитываем настройки, если их меняли для показа уведомлений

        if (!NotificationManagerCompat.from(this).areNotificationsEnabled()) {
            ToastExpander.showMsg(this, getString(R.string.msg_notifications_disabled));
            return;
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            NotificationManager notificationManager = getSystemService(NotificationManager.class);

            if (notificationManager != null) {

                //если был предыдущий тест
                if (!testChannelId.isEmpty() && notificationManager.getNotificationChannel(testChannelId) != null) {
                    notificationManager.deleteNotificationChannel(testChannelId);
                }

                Random r = new Random();
                testChannelId = Integer.toString(r.nextInt(1000));
                NotificationChannel channel;
                final String prefRingtone = queueNumber == 1 ? eventsData.preferences_notifications_ringtone : eventsData.preferences_notifications2_ringtone;
                if (!TextUtils.isEmpty(prefRingtone)) {
                    channel = new NotificationChannel(testChannelId, getString(R.string.pref_Notifications_Notification_Channel_Name), NotificationManager.IMPORTANCE_HIGH);
                    Uri uri = Uri.parse(prefRingtone);
                    if (uri != null) {
                        channel.setSound(uri, new AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                                .build());
                    }
                    channel.enableVibration(true);
                } else {
                    channel = new NotificationChannel(testChannelId, getString(R.string.pref_Notifications_Notification_Channel_Name), NotificationManager.IMPORTANCE_LOW);
                    channel.setSound(null, null);
                    channel.enableVibration(false);
                    channel.setVibrationPattern(null);
                }
                channel.setDescription(getString(R.string.pref_Notifications_Notification_Channel_Description));
                notificationManager.createNotificationChannel(channel);
            }
        }
        eventsData.showNotifications(queueNumber, true, testChannelId);
    }

    private void selectAccounts() {

        try {

            List<String> accountNames = new ArrayList<>();
            List<Integer> accountIcons = new ArrayList<>();
            List<String> accountPackages = new ArrayList<>();
            List<String> choiceList = new ArrayList<>();
            ContactsEvents eventsData = ContactsEvents.getInstance();

            if (!DeviceTools.checkNoContactsAccess(this)) {
                //https://stackoverflow.com/questions/10657096/how-to-get-an-icon-associated-with-specific-account-from-accountmanager-getaccou

                AuthenticatorDescription[] descriptions = AccountManager.get(this).getAuthenticatorTypes();

                //user's online accounts
                Account[] accounts = AccountManager.get(this).getAccounts();
                for (Account account : accounts) {
                    for (AuthenticatorDescription desc : descriptions) {
                        if (account.type.equals(desc.type)) {
                            final String accountName = account.name + " (" + account.type + ")";
                            accountNames.add(accountName);
                            choiceList.add(accountName
                                    + " ["
                                    + eventsData.getContactsEventsCount(account.type, account.name)
                                    + "]"
                            );
                            accountIcons.add(desc.iconId > 0 ? desc.iconId : desc.smallIconId);
                            accountPackages.add(desc.packageName);
                            break;
                        }
                    }
                }

                //raw accounts
                ContentResolver contentResolver = getApplicationContext().getContentResolver();
                Cursor cursor = contentResolver.query(ContactsContract.RawContacts.CONTENT_URI,
                        new String[]{ContactsContract.RawContacts.ACCOUNT_NAME, ContactsContract.RawContacts.ACCOUNT_TYPE},
                        Constants.QUERY_PARAM_DELETED_0,
                        null,
                        null);
                Set<String> accountsList = new HashSet<>();
                if (cursor != null && cursor.getCount() > 0) {

                    if (cursor.moveToFirst()) {
                        final int indexNameColumn = cursor.getColumnIndexOrThrow(ContactsContract.RawContacts.ACCOUNT_NAME);
                        final int indexTypeColumn = cursor.getColumnIndexOrThrow(ContactsContract.RawContacts.ACCOUNT_TYPE);
                        do {
                            String accountName = cursor.getString(indexNameColumn);
                            if (accountName == null) accountName = getString(R.string.account_type_local);

                            accountsList.add(
                                    accountName
                                    + " ("
                                    + cursor.getString(indexTypeColumn)
                                    + ")"
                            );

                        } while (cursor.moveToNext());
                        cursor.close();
                    }
                }
                for (String accountString: accountsList) {
                    if (!accountNames.contains(accountString)) {
                        accountNames.add(accountString);
                        final String accountType = StringUtils.substringBetween(accountString, " (", ")");
                        int accountEventsCount = eventsData.getContactsEventsCount(accountType, null);

                        choiceList.add(accountString
                                + " ["
                                + accountEventsCount
                                + "]"
                        );
                        if (accountString.toLowerCase().contains(Constants.account_sim)) {
                            accountIcons.add(R.drawable.sim_card);
                        } else {
                            accountIcons.add(R.drawable.emo_im_happy);
                        }
                        accountPackages.add(getPackageName());
                    }
                }
                accountsList.add(getString(R.string.msg_none));
                choiceList.add(getString(R.string.msg_none));
                accountNames.add(Constants.account_none);
                accountIcons.add(android.R.drawable.ic_delete);
                accountPackages.add(getPackageName());


            }

            if (!accountNames.isEmpty()) {
                ListAdapter adapter = new AccountsListAdapter(this, choiceList, accountIcons, accountPackages, ta);

                int contactsEventsCount = eventsData.getContactsEventsCount(null, null);
                AlertDialog.Builder builder = new AlertDialog.Builder(new ContextThemeWrapper(this, ContactsEvents.getInstance().preferences_theme.themeDialog))
                        .setTitle(R.string.pref_Accounts_title)
                        .setIcon(android.R.drawable.ic_menu_my_calendar)
                        .setAdapter(adapter, null)
                        .setPositiveButton(R.string.button_ok, (dialog, which) -> {

                            //https://stackoverflow.com/questions/8326830/how-to-uncheck-item-checked-by-setitemchecked
                            SparseBooleanArray checked = ((AlertDialog) dialog).getListView().getCheckedItemPositions();
                            Set<String> checkedAccounts = new HashSet<>();

                            for (int i = 0; i < checked.size(); i++) {
                                if (checked.get(checked.keyAt(i))) {
                                    checkedAccounts.add(accountNames.get(checked.keyAt(i)));
                                }
                            }
                            eventsData.setPreferences_Accounts(checkedAccounts);
                            eventsData.savePreferences();

                            setSummaryForAccounts();
                        })
                        .setNegativeButton(R.string.button_cancel, (dialog, which) -> dialog.cancel())
                        .setNeutralButton(getString(R.string.button_all) + " ["
                                + contactsEventsCount
                                + "]", (dialog, which) -> {
                            eventsData.setPreferences_Accounts(new HashSet<>());
                            eventsData.savePreferences();

                            String value = eventsData.preferences_Accounts.isEmpty() ? getString(R.string.msg_all) :
                                    eventsData.preferences_Accounts.contains(Constants.account_none) ? getString(R.string.msg_none) :
                                            TextUtils.join("\n", eventsData.preferences_Accounts);
                            updateSummary(R.string.pref_Accounts_key, value, getString(R.string.pref_Accounts_summary), 0, 0);
                        })
                        .setCancelable(true);

                AlertDialog alertToShow = builder.create();

                ListView listView = alertToShow.getListView();
                listView.setItemsCanFocus(false);
                listView.setChoiceMode(ListView.CHOICE_MODE_MULTIPLE);

                alertToShow.setOnShowListener(arg0 -> {
                    alertToShow.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(ta.getColor(R.styleable.Theme_dialogButtonColor, 0));
                    alertToShow.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(ta.getColor(R.styleable.Theme_dialogButtonColor, 0));
                    alertToShow.getButton(AlertDialog.BUTTON_NEUTRAL).setTextColor(ta.getColor(R.styleable.Theme_dialogButtonColor, 0));

                    //Только здесь работает

                    final Set<String> preferences_accounts = eventsData.getPreferences_Accounts();
                    for (int i = 0; i < accountNames.size(); i++) {
                        if (preferences_accounts.isEmpty() || preferences_accounts.contains(accountNames.get(i))) {
                            listView.setItemChecked(i, true);
                        }
                    }
                    if (preferences_accounts.isEmpty()) {
                        listView.setItemChecked(accountNames.size() - 1, false);
                    }

                    listView.setOnItemClickListener((parent, view, position, id) -> {
                        if (position == listView.getCount() - 1) {
                            for (int i = 0; i < accountNames.size(); i++) {
                                listView.setItemChecked(i, i >= accountNames.size() - 1);
                            }
                        } else {
                            listView.setItemChecked(accountNames.size() - 1, false);
                        }
                    });
                });

                alertToShow.requestWindowFeature(Window.FEATURE_NO_TITLE);
                alertToShow.show();
            } else {
                AlertDialog.Builder builder = new AlertDialog.Builder(new ContextThemeWrapper(this, ContactsEvents.getInstance().preferences_theme.themeDialog))
                        .setTitle(R.string.pref_Accounts_title)
                        .setMessage(R.string.msg_no_accounts_hint)
                        .setPositiveButton(R.string.button_ok, (dialog, which) -> dialog.cancel())
                        .setCancelable(true);

                AlertDialog alertToShow = builder.create();

                alertToShow.setOnShowListener(arg0 -> alertToShow.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(ta.getColor(R.styleable.Theme_dialogButtonColor, 0)));

                alertToShow.requestWindowFeature(Window.FEATURE_NO_TITLE);
                alertToShow.show();
            }

        } catch (Exception e) {
            Log.e(TAG, e.getMessage(), e);
            ToastExpander.showDebugMsg(this, StringUtils.getMethodName(3) + ": " + e);
        }
    }

    private void selectTheme() {

       try {

           List<String> themeNames = new ArrayList<>(Arrays.asList(getResources().getStringArray(R.array.pref_Theme_entries)));
           List<String> themeNumbers = new ArrayList<>(Arrays.asList(getResources().getStringArray(R.array.pref_Theme_values)));
           List<Integer> themeColors = getResourceColorList(this, R.array.pref_Theme_colors);

           ListAdapter adapter = new ThemeListAdapter(this, themeNames, themeColors, ta);

           AlertDialog.Builder builder = new AlertDialog.Builder(new ContextThemeWrapper(this, ContactsEvents.getInstance().preferences_theme.themeDialog))
                   .setTitle(R.string.pref_Theme_title)
                   .setAdapter(adapter, null)
                   .setNegativeButton(R.string.button_cancel, (dialog, which) -> dialog.cancel())
                   .setCancelable(true);

           AlertDialog alertToShow = builder.create();

           ListView listView = alertToShow.getListView();
           listView.setItemsCanFocus(false);
           listView.setChoiceMode(ListView.CHOICE_MODE_SINGLE);

           listView.setOnItemClickListener((parent, view, position, id) -> {
               eventsData.setPreferences_ThemeNumber(Integer.parseInt(themeNumbers.get(position)));
               eventsData.savePreferences();
               alertToShow.dismiss();
           });

           alertToShow.setOnShowListener(arg0 -> {
               alertToShow.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(ta.getColor(R.styleable.Theme_dialogButtonColor, 0));
               listView.setItemChecked(themeNumbers.indexOf(Integer.toString(eventsData.preferences_theme.prefNumber)), true);
           });

           alertToShow.requestWindowFeature(Window.FEATURE_NO_TITLE);
           alertToShow.show();

       } catch (Exception e) {
           Log.e(TAG, e.getMessage(), e);
           ToastExpander.showDebugMsg(this, StringUtils.getMethodName(3) + ": " + e);
       }
    }

    private void selectIconPack() {

        try {

            List<String> packEntries = new ArrayList<>(Arrays.asList(getResources().getStringArray(R.array.pref_IconPack_entries)));
            List<String> packValues = new ArrayList<>(Arrays.asList(getResources().getStringArray(R.array.pref_IconPack_values)));
            List<Integer> packIcons = getResourceList(this, R.array.pref_IconPack_photos);

            ListAdapter adapter = new ImageSelectAdapter(this, packEntries, packIcons, ImageSelectAdapter.Scale.ONE_THIRD, ta);

            AlertDialog.Builder builder = new AlertDialog.Builder(new ContextThemeWrapper(this, ContactsEvents.getInstance().preferences_theme.themeDialog))
                    .setTitle(R.string.pref_IconPack_title)
                    .setAdapter(adapter, null)
                    .setNegativeButton(R.string.button_cancel, (dialog, which) -> dialog.cancel())
                    .setCancelable(true);

            AlertDialog alertToShow = builder.create();

            ListView listView = alertToShow.getListView();
            listView.setItemsCanFocus(false);
            listView.setChoiceMode(ListView.CHOICE_MODE_SINGLE);
            List<String> packIds = new ArrayList<>(Arrays.asList(getResources().getStringArray(R.array.pref_IconPack_values)));

            listView.setOnItemClickListener((parent, view, position, id) -> {
                eventsData.setPreferences_IconPackNumber(Integer.parseInt(packIds.get(position)));
                eventsData.savePreferences();
                ImageUtils.initIconPack(eventsData.getPreferences_IconPackNumber(), eventsData.preferences_IconPackImages_M, eventsData.preferences_IconPackImages_F);
                alertToShow.dismiss();

                String value = packEntries.get(packValues.indexOf(packIds.get(position)));
                @DrawableRes int drawable = packIcons.get(packValues.indexOf(packIds.get(position)));
                updateSummary(R.string.pref_IconPack_key, value, getString(R.string.pref_IconPack_description), 0, drawable);
            });

            alertToShow.setOnShowListener(arg0 -> {
                alertToShow.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(ta.getColor(R.styleable.Theme_dialogButtonColor, 0));
                listView.setItemChecked(packIds.indexOf(String.valueOf(eventsData.getPreferences_IconPackNumber())), true);
            });

            alertToShow.requestWindowFeature(Window.FEATURE_NO_TITLE);
            alertToShow.show();

        } catch (Exception e) {
            Log.e(TAG, e.getMessage(), e);
            ToastExpander.showDebugMsg(this, StringUtils.getMethodName(3) + ": " + e);
        }
    }

    private void selectIcon() {

        try {
            List<String> iconNames = new ArrayList<>(Arrays.asList(getResources().getStringArray(R.array.pref_Icon_entries)));
            List<String> iconIDs = new ArrayList<>(Arrays.asList(getResources().getStringArray(R.array.pref_Icon_values)));
            List<Integer> iconImages = getResourceList(this, R.array.pref_Icon_photos);

            ListAdapter adapter = new ImageSelectAdapter(this, iconNames, iconImages, ImageSelectAdapter.Scale.SQUARED, ta);

            AlertDialog.Builder builder = new AlertDialog.Builder(new ContextThemeWrapper(this, ContactsEvents.getInstance().preferences_theme.themeDialog))
                    .setTitle(R.string.pref_Icon_title)
                    .setAdapter(adapter, null)
                    .setNegativeButton(R.string.button_cancel, (dialog, which) -> dialog.cancel())
                    .setCancelable(true);

            AlertDialog alertToShow = builder.create();

            ListView listView = alertToShow.getListView();
            listView.setItemsCanFocus(false);
            listView.setChoiceMode(ListView.CHOICE_MODE_SINGLE);

            listView.setOnItemClickListener((parent, view, position, id) -> {
                String newIcon = iconIDs.get(position);
                if (newIcon.equals(eventsData.preferences_Icon)) {
                    alertToShow.dismiss();
                    return;
                }
                eventsData.setPreferences_Icon(newIcon);
                eventsData.savePreferences();
                alertToShow.dismiss();

                // Показываем системный Toast (он переживёт перезапуск процесса, в отличие от Snackbar!)
                android.widget.Toast.makeText(
                        getApplicationContext(),
                        getString(R.string.msg_icon_changed, newIcon),
                        android.widget.Toast.LENGTH_SHORT
                ).show();

                // Перезапускаем SettingsActivity в новой задаче, чтобы после убийства старой задачи окно осталось открытым
                Intent restartIntent = new Intent(this, SettingsActivity.class);
                restartIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(restartIntent);

                // Меняем иконку с небольшой задержкой (150 мс), чтобы новый Task успел стартовать
                new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(() -> eventsData.setAppIcon(), 150);
            });


            alertToShow.setOnShowListener(arg0 -> {
                alertToShow.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(ta.getColor(R.styleable.Theme_dialogButtonColor, 0));
                listView.setItemChecked(iconIDs.indexOf(eventsData.preferences_Icon), true);
            });

            alertToShow.requestWindowFeature(Window.FEATURE_NO_TITLE);
            alertToShow.show();

        } catch (Exception e) {
            Log.e(TAG, e.getMessage(), e);
            ToastExpander.showDebugMsg(this, StringUtils.getMethodName(3) + ": " + e);
        }
    }

    private void selectCalendars(String eventType) {

        try {

            AppDateUtils.fillCalendarList(eventsData.getContext(), eventsData.map_calendars, eventsData.map_calendars_colors);

            if (eventsData.map_calendars.isEmpty()) {

                AlertDialog.Builder builder = new AlertDialog.Builder(new ContextThemeWrapper(this, ContactsEvents.getInstance().preferences_theme.themeDialog))
                        .setTitle(R.string.pref_CustomEvents_Calendars_title)
                        .setMessage(R.string.msg_no_calendars_hint)
                        .setPositiveButton(R.string.button_ok, (dialog, which) -> dialog.cancel())
                        .setCancelable(true);

                AlertDialog alertToShow = builder.create();
                alertToShow.setOnShowListener(arg0 -> alertToShow.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(ta.getColor(R.styleable.Theme_dialogButtonColor, 0)));
                alertToShow.requestWindowFeature(Window.FEATURE_NO_TITLE);
                alertToShow.show();
                return;
            }

            ArrayList<String> calIDs = new ArrayList<>();
            ArrayList<String> calTitles = new ArrayList<>();
            List<Integer> calColors = new ArrayList<>();
            ArrayList<Boolean> calSelected = new ArrayList<>();

            Set<String> preferences_calendars = eventsData.getPreferences_Calendars(eventType);
            for (Map.Entry<String,String> entry: eventsData.map_calendars.entrySet()) {
                calIDs.add(entry.getKey());
                String[] calendarInfo = StringUtils.getKeyParts(entry.getValue());
                String calTitle = calendarInfo[0].concat(" ");
                if (eventsData.isFeatureEnabled(Constants.FEATURE_ADV_INFO)) {
                    if (calendarInfo.length > 2 && calendarInfo[2].equals("0"))
                        calTitle = calTitle + "🙈"; // Невидимый календарь
                    if (calendarInfo.length > 3 && calendarInfo[3].equals("1"))
                        calTitle = calTitle + "🔒"; // Только для чтения
                }
                calTitles.add(
                        calTitle
                                + "["
                                + eventsData.getCalendarEventsCount(entry.getKey())
                                + "]"
                );
                String calId = StringUtils.getHash(Constants.eventSourceCalendarPrefix + entry.getKey());
                if (eventsData.map_calendars_colors.containsKey(calId)) {
                    calColors.add(eventsData.map_calendars_colors.get(calId));
                } else calColors.add(null);
                calSelected.add(preferences_calendars.contains(entry.getKey()));
            }

            ListAdapter adapter = new ContactsEvents.MultiCheckboxesAdapter(this, calTitles, null, null, null, calColors, ta);

            AlertDialog.Builder builder = new AlertDialog.Builder(new ContextThemeWrapper(this, ContactsEvents.getInstance().preferences_theme.themeDialog))
                    .setTitle(R.string.pref_CustomEvents_Calendars_title)
                    .setIcon(android.R.drawable.ic_menu_month)
                    .setAdapter(adapter, null)
                    .setPositiveButton(R.string.button_ok, (dialog, which) -> {

                        Set<String> toStore = new HashSet<>();
                        SparseBooleanArray checked = ((AlertDialog) dialog).getListView().getCheckedItemPositions();
                        for (int i = 0; i < checked.size(); i++) {
                            if (checked.get(checked.keyAt(i))) {
                                toStore.add(calIDs.get(checked.keyAt(i)));
                            }
                        }
                        eventsData.setPreferences_Calendars(eventType, toStore);
                        eventsData.savePreferences();
                        eventsData.clearDaysTypesAndInfo();

                        setSummaryForCalendars(eventType);

                        dialog.cancel();
                    })
                    .setNegativeButton(R.string.button_cancel, (dialog, which) -> dialog.cancel())
                    .setCancelable(true);

            AlertDialog alertToShow = builder.create();

            ListView listView = alertToShow.getListView();
            listView.setItemsCanFocus(false);
            listView.setChoiceMode(ListView.CHOICE_MODE_MULTIPLE);

            alertToShow.setOnShowListener(arg0 -> {
                alertToShow.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(ta.getColor(R.styleable.Theme_dialogButtonColor, 0));
                alertToShow.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(ta.getColor(R.styleable.Theme_dialogButtonColor, 0));

                //Только здесь работает
                for (int i = 0; i < calTitles.size(); i++) {
                    if (calSelected.get(i)) {
                        listView.setItemChecked(i, true);
                    }
                }
            });

            alertToShow.requestWindowFeature(Window.FEATURE_NO_TITLE);
            alertToShow.show();

        } catch (Exception e) {
            Log.e(TAG, e.getMessage(), e);
            ToastExpander.showDebugMsg(this, StringUtils.getMethodName(3) + ": " + e);
        }
    }

    private void selectRingtone(int queueNumber, String prefRingtone) {

        try {

            new AlertDialog.Builder(new ContextThemeWrapper(this, eventsData.preferences_theme.themeDialog))
                    .setIcon(R.drawable.ic_menu_notify)
                    .setTitle(R.string.pref_Notifications_Ringtone_dialog_title)
                    .setItems(new CharSequence[]{
                            getString(R.string.pref_Notifications_Ringtone_choice_system),     // → открывает RingtoneManager без Default/Silent
                            getString(R.string.pref_Notifications_Ringtone_choice_file),          // → ACTION_OPEN_DOCUMENT
                            getString(R.string.pref_Notifications_Ringtone_choice_default), // → Settings.System.DEFAULT_NOTIFICATION_URI
                            getString(R.string.pref_Notifications_Ringtone_choice_silent)              // → ""
                    }, (dialog, which) -> {

                        runningQueue = queueNumber;
                        if (which == 0) {

                            try {
                                // Системные мелодии
                                Intent intent = new Intent(RingtoneManager.ACTION_RINGTONE_PICKER);
                                intent.putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALL);
                                intent.putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, false);
                                intent.putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false);
                                intent.putExtra(RingtoneManager.EXTRA_RINGTONE_DEFAULT_URI, Settings.System.DEFAULT_NOTIFICATION_URI);
                                if (!TextUtils.isEmpty(prefRingtone)) {
                                    try {
                                        Uri ringtoneUri = Uri.parse(prefRingtone);
                                        // Проверяем, не content:// ли это от чужого приложения
                                        if ("content".equals(ringtoneUri.getScheme())) {
                                            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                                        }
                                        intent.putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, ringtoneUri);
                                    } catch (Exception e) {
                                        Log.w(TAG, "Invalid ringtone URI: " + prefRingtone, e);
                                    }
                                }
                                // Проверка на разрешённый запуск
                                if (intent.resolveActivity(getPackageManager()) != null) {
                                    startActivityForResult(intent, Constants.RESULT_PICK_RINGTONE);
                                } else {
                                    Log.w(TAG, "No activity found for ringtone picker");
                                }
                            } catch (ActivityNotFoundException | SecurityException e) {
                                Log.e(TAG,
                                        "Ringtone picker failed on " + Build.MANUFACTURER + " " + Build.MODEL +
                                                " | Android " + Build.VERSION.RELEASE + " (SDK " + Build.VERSION.SDK_INT + ")",
                                        e);
                            }

                        } else if (which == 1) {

                            try {
                                // Свой файл
                                Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                                intent.addCategory(Intent.CATEGORY_OPENABLE);
                                intent.setType("audio/*");
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    intent.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{
                                            "audio/mpeg", "audio/ogg", "audio/aac", "audio/wav"
                                    });
                                }
                                intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                                // Проверяем, есть ли обработчик
                                if (intent.resolveActivity(getPackageManager()) != null) {
                                    startActivityForResult(intent, Constants.RESULT_PICK_CUSTOM_RINGTONE);
                                } else {
                                    Log.w(TAG, "No document picker available");
                                    ToastExpander.showInfoMsg(this, getString(R.string.msg_no_file_picker));
                                }
                            } catch (ActivityNotFoundException | SecurityException e) {
                                Log.e("SettingsActivity", "Failed to launch document picker", e);
                            }

                        } else if (which == 2) {

                            Uri oldUri;
                            if (runningQueue == 1) {
                                oldUri = TextUtils.isEmpty(eventsData.preferences_notifications_ringtone) ? null : Uri.parse(eventsData.preferences_notifications_ringtone);
                                eventsData.preferences_notifications_ringtone = Settings.System.DEFAULT_NOTIFICATION_URI.toString();
                            } else {
                                oldUri = TextUtils.isEmpty(eventsData.preferences_notifications2_ringtone) ? null : Uri.parse(eventsData.preferences_notifications2_ringtone);
                                eventsData.preferences_notifications2_ringtone = Settings.System.DEFAULT_NOTIFICATION_URI.toString();
                            }
                            eventsData.savePreferences();

                            // Удаляем неиспользуемый файл
                            removeUselessMelody(oldUri);

                            runningQueue = 0;
                            setSummaryForNotificationsRingtone();

                        } else {

                            Uri oldUri;
                            if (runningQueue == 1) {
                                oldUri = TextUtils.isEmpty(eventsData.preferences_notifications_ringtone) ? null : Uri.parse(eventsData.preferences_notifications_ringtone);
                                eventsData.preferences_notifications_ringtone = "";
                            } else {
                                oldUri = TextUtils.isEmpty(eventsData.preferences_notifications2_ringtone) ? null : Uri.parse(eventsData.preferences_notifications2_ringtone);
                                eventsData.preferences_notifications2_ringtone = "";
                            }
                            eventsData.savePreferences();

                            // Удаляем неиспользуемый файл
                            removeUselessMelody(oldUri);

                            runningQueue = 0;
                            setSummaryForNotificationsRingtone();
                        }
                    })
                    .show();

        } catch (Exception e) {
            Log.e(TAG, e.getMessage(), e);
            ToastExpander.showDebugMsg(this, StringUtils.getMethodName(3) + ": " + e);
        }
    }

    /** Получение человекочитаемого имени файла из Uri
     * @param uri Uri файла
     * @return Имя файла
     */
    private String getDisplayNameFromUri(Uri uri) {
        String displayName = null;

        // 1. Из query-параметров (системная мелодия)
        if (uri.getQuery() != null) {
            String query = uri.getQuery();
            for (String param : query.split("&")) {
                if (param.startsWith("title=")) {
                    return Uri.decode(param.substring(6));
                }
            }
        }

        // 2. Попробуем стандартный способ (для SAF)
        if (ContentResolver.SCHEME_CONTENT.equals(uri.getScheme())) {
            try (Cursor cursor = getContentResolver().query(uri, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
                if (cursor != null && cursor.moveToFirst()) {
                    int displayNameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                    if (displayNameIndex >= 0) {
                        displayName = cursor.getString(displayNameIndex);
                    }
                }
            } catch (Exception e) { /**/ }
        }

        // 3. Если имя выглядит как техническое (например, "sound_picker_track_59.ogg") — попробуем MediaStore
        if (displayName == null || displayName.startsWith("sound_picker_") ||
                displayName.matches(".*_\\d+\\.(mp3|ogg|wav|m4a)")) {

            // Проверяем, что URI из MediaStore
            if (uri.toString().startsWith("content://media/")) {
                try {
                    // Извлекаем ID из URI: content://media/.../media/123 → 123
                    List<String> pathSegments = uri.getPathSegments();
                    if (!pathSegments.isEmpty()) {
                        String id = pathSegments.get(pathSegments.size() - 1);
                        long audioId = Long.parseLong(id);
                        Uri mediaUri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, audioId);
                        try (Cursor cursor = getContentResolver().query(mediaUri, new String[]{MediaStore.Audio.Media.TITLE}, null, null, null)) {
                            if (cursor != null && cursor.moveToFirst()) {
                                int titleIndex = cursor.getColumnIndex(MediaStore.Audio.Media.TITLE);
                                if (titleIndex >= 0) {
                                    String title = cursor.getString(titleIndex);
                                    if (title != null && !title.isEmpty()) return title;
                                }
                            }
                        }
                    }
                } catch (Exception e) { /**/ }
            }
        }

        // 4. Имя файла
        if (displayName == null || displayName.isEmpty()) {
            displayName = uri.getLastPathSegment();
        }

        return displayName != null ? displayName : "sound";
    }

    /**
     * Возвращает человекочитаемое имя рингтона, если getTitle() недоступен
     */
    private String getFallbackRingtoneName(Uri uri) {
        if (uri == null) return getString(R.string.msg_unknown);

        // 1. Попробуем получить имя из query-параметров (как в getDisplayNameFromUri)
        if (uri.getQueryParameter(Constants.EXTRA_TITLE) != null) {
            return uri.getQueryParameter(Constants.EXTRA_TITLE);
        }

        // 2. Попробуем DISPLAY_NAME через ContentResolver
        if (ContentResolver.SCHEME_CONTENT.equals(uri.getScheme())) {
            try (Cursor cursor = getContentResolver().query(uri, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
                if (cursor != null && cursor.moveToFirst()) {
                    int idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                    if (idx >= 0) {
                        String name = cursor.getString(idx);
                        if (name != null && !name.isEmpty()) return name;
                    }
                }
            } catch (Exception e) {
                // Игнорируем, идём дальше
            }
        }

        // 3. Последняя попытка: имя из пути
        String name = uri.getLastPathSegment();
        if (name != null && !name.isEmpty()) {
            // Убираем расширение для красоты
            int dot = name.lastIndexOf('.');
            if (dot > 0) name = name.substring(0, dot);
            return name;
        }

        // 4. Дефолт
        return getString(R.string.msg_unknown);
    }

    /** Получение имени файла из Uri
     * @param uri Uri файла
     * @return Имя файла
     */
    private String getFileNameFromFileProviderUri(Uri uri) {
        if (uri == null || !ContentResolver.SCHEME_CONTENT.equals(uri.getScheme())) return null;
        String path = uri.getPath();
        if (path == null || path.isEmpty()) return null;
        int lastSlash = path.lastIndexOf("/");
        return (lastSlash >= 0) ? path.substring(lastSlash + 1) : path;
    }

    /** Удаляет недопустимые символы в имени файла
     * @param name Имя файла
     * @return Корректное имя файла
     */
    private String sanitizeFileName(String name) {
        if (name == null || name.isEmpty()) return "ringtone";
        return name.replaceAll("[\\\\/:*?\"<>|]", "_")
                .replaceAll("\\s+", "_"); // пробелы → подчёркивания
    }

    /** Определитель, что URI — из FileProvider
     * @param uri Uri
     * @return Результат
     */
    private boolean isFileProviderUri(Uri uri) {
        if (uri == null || !ContentResolver.SCHEME_CONTENT.equals(uri.getScheme())) return false;
        String authority = uri.getAuthority();
        return authority != null && authority.equals(getPackageName() + ".fileprovider");
    }

    private void editRules() {

        try {

            int themeEditText;
            if (ContactsEvents.getInstance().preferences_theme.themeEditText != 0) {
                themeEditText = ContactsEvents.getInstance().preferences_theme.themeEditText;
            } else {
                themeEditText = ContactsEvents.themeEditText_default;
            }

            AlertDialog.Builder builder = new AlertDialog.Builder(new ContextThemeWrapper(this, themeEditText));
            builder.setTitle(R.string.pref_CustomEvents_Birthday_Calendars_Rules_title);
            builder.setIcon(android.R.drawable.ic_menu_edit);
            builder.setMessage(R.string.pref_CustomEvents_Birthday_Calendars_Rules_hint);

            //https://stackoverflow.com/questions/10903754/input-text-dialog-android
            final EditText input = new EditText(this);
            input.setInputType(InputType.TYPE_CLASS_TEXT);
            input.setText(eventsData.preferences_birthday_calendars_rules);
            input.setSingleLine(false);
            input.setHintTextColor(ta.getColor(R.styleable.Theme_dialogHintColor, 0));
            input.setTextColor(ta.getColor(R.styleable.Theme_dialogTextColor, 0));

            builder.setView(input);

            builder.setPositiveButton(R.string.button_ok, (dialog, which) -> {/**/});
            builder.setNegativeButton(R.string.button_cancel, (dialog1, which) -> dialog1.cancel());

            AlertDialog  alertToShow = builder.create();

            //https://stackoverflow.com/questions/27965662/how-can-i-change-default-dialog-button-text-color-in-android-5
            alertToShow.setOnShowListener(arg0 -> {
                alertToShow.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(ta.getColor(R.styleable.Theme_dialogButtonColor, 0));
                alertToShow.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(ta.getColor(R.styleable.Theme_dialogButtonColor, 0));
            });

            alertToShow.requestWindowFeature(Window.FEATURE_NO_TITLE);
            //https://stackoverflow.com/questions/4054662/displaying-soft-keyboard-whenever-alertdialog-builder-object-is-opened/6123935#6123935
            //https://stackoverflow.com/questions/5593053/open-soft-keyboard-programmatically
            input.requestFocus();
            if (alertToShow.getWindow() != null) alertToShow.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
            alertToShow.show();
            if (alertToShow.getWindow() != null) {
                alertToShow.getWindow().setBackgroundDrawable(new ColorDrawable(ta.getColor(R.styleable.Theme_editTextBackgroundCustom, 0)));
            }

            //https://stackoverflow.com/questions/15362122/change-font-size-for-an-alertdialog-message
            TextView textView = alertToShow.findViewById(android.R.id.message);
            if (textView != null) {
                textView.setTextSize(12);
                textView.setTextColor(ta.getColor(R.styleable.Theme_dialogTextColor, 0));
                textView.setHintTextColor(ta.getColor(R.styleable.Theme_dialogHintColor, 0));
            }

            //https://stackoverflow.com/questions/2620444/how-to-prevent-a-dialog-from-closing-when-a-button-is-clicked
            alertToShow.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {

                String rules = input.getText().toString().trim();

                if (!rules.isEmpty()) {
                    final int rStartIndex = rules.indexOf(Constants.RULE_TAG_NAME);
                    if (rStartIndex == -1) {
                        ToastExpander.showInfoMsg(this, getString(R.string.pref_CustomEvents_Birthday_Calendars_Rules_msg_no_tags));
                        return;
                    } else if (rules.indexOf(Constants.RULE_TAG_NAME, rStartIndex + 1) > -1 && rules.indexOf("|", rStartIndex) == -1) {
                        ToastExpander.showInfoMsg(this, getString(R.string.pref_CustomEvents_Birthday_Calendars_Rules_msg_tags_error));
                        return;
                    }
                }

                eventsData.preferences_birthday_calendars_rules = rules;
                eventsData.savePreferences();
                alertToShow.dismiss();

                String storedValue = (rules.isEmpty() ? getString(R.string.pref_CustomEvents_Birthday_Calendars_Rules_default) : rules).replace("|", "\n");
                updateSummary(R.string.pref_CustomEvents_Birthday_Calendars_Rules_key,
                        storedValue, getString(R.string.pref_CustomEvents_Birthday_Calendars_Rules_summary), 0, 0);

            });

        } catch (Exception e) {
            Log.e(TAG, e.getMessage(), e);
            ToastExpander.showDebugMsg(this, StringUtils.getMethodName(3) + ": " + e);
        }

    }

    //https://habr.com/ru/post/203884/
    private void selectFiles(@NonNull String eventType) {

        try {

            ArrayList<String> filesPaths = new ArrayList<>(); //Только видимая часть
            ArrayList<String> filesFullData = new ArrayList<>(); //Вся информация о файле
            ArrayList<Boolean> filesSelected = new ArrayList<>();
            boolean[] sel = new boolean[0];

            if (filesList != null) {
                sel = new boolean[filesList.size()];
                int ind = 0;
                for (String file : filesList) {
                    filesPaths.add(
                            file.split(Constants.REGEX_BAR)[0]
                                + " ["
                                + eventsData.getFileEventsCount(file, eventType, eventType.equals(Constants.Type_MultiEvent))
                                + "]"
                    );
                    filesFullData.add(file);
                    filesSelected.add(true);
                    sel[ind] = filesSelected.get(ind);
                    ind++;
                }
            }

            AlertDialog.Builder builder = new AlertDialog.Builder(new ContextThemeWrapper(this, ContactsEvents.getInstance().preferences_theme.themeDialog))
                    .setTitle(R.string.pref_CustomEvents_LocalFiles_title)
                    .setIcon(android.R.drawable.ic_menu_save)
                    .setPositiveButton(R.string.button_ok, (dialog, which) -> {

                        Set<String> toStore = new HashSet<>();
                        String file;
                        Uri uri = null;
                        for (int i = 0; i < filesSelected.size(); i++) {
                            file = filesFullData.get(i);
                            if (filesSelected.get(i)) {
                                toStore.add(file);
                            } else {
                                String[] fileDetails = file.split(Constants.REGEX_BAR);
                                try {
                                    uri = Uri.parse(fileDetails[1]);
                                } catch (NullPointerException e) { /**/ }
                                if (uri != null) {
                                    try {
                                        getContentResolver().releasePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
                                    } catch (RuntimeException e) { /**/ }
                                }
                            }

                        }
                        eventsData.setPreferences_Files(eventType, toStore);
                        eventsData.savePreferences();
                        eventsData.clearDaysTypesAndInfo();

                        setSummaryForFiles(eventType);

                        dialog.cancel();
                    })
                    .setNegativeButton(R.string.button_cancel, (dialog, which) -> dialog.cancel())
                    .setNeutralButton(R.string.button_choose, (dialog, which) -> {

                        filesList = new HashSet<>();
                        String file;
                        Uri uri = null;
                        for (int i = 0; i < filesSelected.size(); i++) {
                            file = filesFullData.get(i);
                            if (filesSelected.get(i)) {
                                filesList.add(file);
                            } else {
                                String[] fileDetails = file.split(Constants.REGEX_BAR);
                                try {
                                    uri = Uri.parse(fileDetails[1]);
                                } catch (NullPointerException e) { /**/ }
                                if (uri != null) {
                                    try {
                                        getContentResolver().releasePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
                                    } catch (RuntimeException e) { /**/ }
                                }
                            }
                        }

                        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                        intent.addCategory(Intent.CATEGORY_OPENABLE);
                        intent.setType("*/*");
                        String[] mimeTypes;
                        if (eventType.equals(Constants.EventType_BirthDay) || eventType.equals(Constants.Type_MultiEvent)) {
                            mimeTypes = new String[]{
                                    "text/plain",
                                    "text/calendar",
                                    "text/vcard",
                                    "text/x-vcard"
                            };
                        } else {
                            mimeTypes = new String[]{
                                    "text/plain",
                                    "text/calendar"
                            };
                        }
                        intent.putExtra(Intent.EXTRA_MIME_TYPES, mimeTypes);
                        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION | Intent.FLAG_GRANT_PREFIX_URI_PERMISSION);
                        try {
                            startActivityForResult(intent, Constants.RESULT_PICK_FILE);
                        } catch (android.content.ActivityNotFoundException e) { /**/ }
                    })
                    .setCancelable(true);

            if (filesPaths.isEmpty()) {
                builder.setMessage(R.string.msg_no_files_selected);
            } else {
                builder.setMultiChoiceItems(filesPaths.toArray(new CharSequence[0]), sel, (dialog, which, isChecked) -> filesSelected.set(which, isChecked));
            }

            AlertDialog alertToShow = builder.create();
            ListView listView = alertToShow.getListView();

            alertToShow.setOnShowListener(arg0 -> {
                alertToShow.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(ta.getColor(R.styleable.Theme_dialogButtonColor, 0));
                alertToShow.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(ta.getColor(R.styleable.Theme_dialogButtonColor, 0));

                if (!filesPaths.isEmpty()) {
                    listView.setOnItemLongClickListener((parent, view, position, id) -> {

                        String[] fileDetails = filesFullData.get(position).split(Constants.REGEX_BAR);
                        Uri uri = Uri.parse(fileDetails[1]);
                        if (uri != null) {
                            DeviceTools.launchIntentOnFile(this, uri);
                        }
                        return true;
                    });
                }
            });

            alertToShow.requestWindowFeature(Window.FEATURE_NO_TITLE);
            alertToShow.show();

        } catch (Exception e) {
            Log.e(TAG, e.getMessage(), e);
            ToastExpander.showDebugMsg(this, StringUtils.getMethodName(3) + ": " + e);
        }

    }

    private void selectAlarmTime(int queueNumber, int prefAlarmHour, int prefAlarmMinute) {

        try {

            final TimePicker timePicker = new TimePicker(this);
            timePicker.setIs24HourView(DateFormat.is24HourFormat(this));
            timePicker.setCurrentHour(prefAlarmHour);
            timePicker.setCurrentMinute(prefAlarmMinute);

            new AlertDialog.Builder(this)
                    .setTitle(R.string.pref_Notifications_AlarmHour_title)
                    .setPositiveButton(R.string.button_ok, (dialog, which) -> {
                        int hour = Build.VERSION.SDK_INT >= 23 ? timePicker.getHour() : timePicker.getCurrentHour();
                        int minute = Build.VERSION.SDK_INT >= 23 ? timePicker.getMinute() : timePicker.getCurrentMinute();
                        eventsData.setPreferences_AlarmTime(queueNumber, hour, minute);
                        eventsData.savePreferences();

                        setSummaryForNotificationsAlarmHour();
                    })
                    .setNegativeButton(R.string.button_cancel, (dialog, which) -> dialog.dismiss())
                    .setView(timePicker)
                    .show();

        } catch (Exception e) {
            Log.e(TAG, e.getMessage(), e);
            ToastExpander.showDebugMsg(this, StringUtils.getMethodName(3) + ": " + e);
        }
    }

    private void selectFontMagnify() {

        try {

            boolean useCustomLayout = eventsData.isFeatureEnabled(Constants.FEATURE_EDIT_LAYOUT);

            int dimen_details = (int) (eventsData.dimen_List_details / eventsData.displayMetrics_density);
            int dimen_name = (int) (eventsData.dimen_List_name / eventsData.displayMetrics_density);
            int dimen_date = (int) (eventsData.dimen_list_date / eventsData.displayMetrics_density);
            int dimen_photo = (int) (eventsData.dimen_list_photo / eventsData.displayMetrics_density);

            final AlertDialog.Builder builder = new AlertDialog.Builder(
                    new ContextThemeWrapper(this, ContactsEvents.getInstance().preferences_theme.themeDialog))
                    .setTitle(R.string.pref_List_FontMagnify_title)
                    .setIcon(R.drawable.ic_menu_find)
                    .setPositiveButton(R.string.button_ok, null)
                    .setNegativeButton(R.string.button_cancel, (dialog, which) -> dialog.cancel())
                    .setNeutralButton(R.string.button_reset, null);

            AlertDialog dialog = builder.create();
            View view = View.inflate(
                    new ContextThemeWrapper(this, ContactsEvents.getInstance().preferences_theme.themeDialog),
                    R.layout.dialog_fontmagnify, null);

            ViewStub entryStub = view.findViewById(R.id.entry_stub);
            if (entryStub != null) {
                entryStub.setLayoutResource(useCustomLayout ? R.layout.entry_main_custom : R.layout.entry_main);
                entryStub.inflate();

                if (useCustomLayout) {
                    // Адаптируем layout для диалога
                    LinearLayout ageAndDates = view.findViewById(R.id.ageAndDates);
                    if (ageAndDates != null) {
                        LinearLayout.LayoutParams params = (LinearLayout.LayoutParams) ageAndDates.getLayoutParams();
                        params.height = LinearLayout.LayoutParams.WRAP_CONTENT;
                        params.weight = 0f; // Убираем weight, чтобы не конфликтовал с wrap_content
                        ageAndDates.setLayoutParams(params);
                    }
                    LinearLayout columnRight = view.findViewById(R.id.columnRight);
                    if (columnRight != null) {
                        LinearLayout.LayoutParams paramsRight = (LinearLayout.LayoutParams) columnRight.getLayoutParams();
                        paramsRight.height = LinearLayout.LayoutParams.WRAP_CONTENT; // Меняем с match_parent
                        columnRight.setLayoutParams(paramsRight);
                    }
                }
            }

            // Создаём ScrollView с ограниченной высотой
            ScrollView scrollView = new ScrollView(new ContextThemeWrapper(this, ContactsEvents.getInstance().preferences_theme.themeDialog)) {
                @Override
                protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
                    // Ограничиваем высоту ScrollView 70% от высоты экрана
                    int maxHeight = (int) (getResources().getDisplayMetrics().heightPixels * 0.7);
                    heightMeasureSpec = MeasureSpec.makeMeasureSpec(maxHeight, MeasureSpec.AT_MOST);
                    super.onMeasure(widthMeasureSpec, heightMeasureSpec);
                }
            };
            scrollView.addView(view, new ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT));

            dialog.setView(scrollView);


            //Данные события
            ImageView iconEvent = view.findViewById(R.id.entryEventIcon);
            if (iconEvent != null) iconEvent.setImageBitmap(ImageUtils.getBitmap(this, R.drawable.ic_event_birthday));

            ImageView photoEvent = view.findViewById(R.id.entryPhotoImageView);
            if (photoEvent != null) {
                final Integer idPhoto = eventsData.preferences_IconPackImages_M.get(0);
                if (idPhoto != null) {
                    photoEvent.setImageResource(idPhoto);
                } else {
                    photoEvent.setImageResource(R.drawable.ic_pack00_m1);
                }
            }

            //Размер: Срок до события
            TextView seek1_label = view.findViewById(R.id.seek1_label);
            seek1_label.setText(getString(R.string.pref_List_FontMagnify_seek_distance));

            SeekBar seekDistance = view.findViewById(R.id.seekDistance);
            seekDistance.setProgress(eventsData.preferences_list_magnify_distance + 5);

            TextView seek1_progress = view.findViewById(R.id.seek1_progress);
            seek1_progress.setText(getString(R.string.pref_List_FontMagnify_progress, String.valueOf(100 + (seekDistance.getProgress() - 5) * 10)));

            TextView event_distance = view.findViewById(R.id.entryDayDistanceTextView);
            event_distance.setTextSize(TypedValue.COMPLEX_UNIT_SP, (float) (dimen_details * (1 + (seekDistance.getProgress() - 5) * 0.1)));

            seekDistance.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                    seek1_progress.setText(getString(R.string.pref_List_FontMagnify_progress, String.valueOf(100 + (seekDistance.getProgress() - 5) * 10)));
                    event_distance.setTextSize(TypedValue.COMPLEX_UNIT_SP, (float) (dimen_details * (1 + (seekDistance.getProgress() - 5) * 0.1)));
                }
                @Override
                public void onStartTrackingTouch(SeekBar seekBar) {}
                @Override
                public void onStopTrackingTouch(SeekBar seekBar) {}
            });
            UiTools.setupSeekBarButtons(view, seekDistance, R.id.btnDistanceMinus, R.id.btnDistancePlus);

            //Размер: ФИО
            TextView seek2_label = view.findViewById(R.id.seek2_label);
            seek2_label.setText(getString(R.string.pref_List_FontMagnify_seek_name));

            SeekBar seekName = view.findViewById(R.id.seekName);
            seekName.setProgress(eventsData.preferences_list_magnify_name + 5);

            TextView seek2_progress = view.findViewById(R.id.seek2_progress);
            seek2_progress.setText(getString(R.string.pref_List_FontMagnify_progress, String.valueOf(100 + (seekName.getProgress() - 5) * 10)));

            TextView event_title = view.findViewById(R.id.entryNameTextView);
            event_title.setTextSize(TypedValue.COMPLEX_UNIT_SP, (float) (dimen_name * (1 + (seekName.getProgress() - 5) * 0.1)));

            seekName.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                    seek2_progress.setText(getString(R.string.pref_List_FontMagnify_progress, String.valueOf(100 + (seekName.getProgress() - 5) * 10)));
                    event_title.setTextSize(TypedValue.COMPLEX_UNIT_SP, (float) (dimen_name * (1 + (seekName.getProgress() - 5) * 0.1)));
                }
                @Override
                public void onStartTrackingTouch(SeekBar seekBar) {}
                @Override
                public void onStopTrackingTouch(SeekBar seekBar) {}
            });
            UiTools.setupSeekBarButtons(view, seekName, R.id.btnNameMinus, R.id.btnNamePlus);

            //Размер: Детали
            TextView seek3_label = view.findViewById(R.id.seek3_label);
            seek3_label.setText(getString(R.string.pref_List_FontMagnify_seek_details));

            SeekBar seekLabel = view.findViewById(R.id.seekDetails);
            seekLabel.setProgress(eventsData.preferences_list_magnify_details + 5);

            TextView seek3_progress = view.findViewById(R.id.seek3_progress);
            seek3_progress.setText(getString(R.string.pref_List_FontMagnify_progress, String.valueOf(100 + (seekLabel.getProgress() - 5) * 10)));

            TextView event_details = view.findViewById(R.id.entryEventDetailsTextView);
            event_details.setTextSize(TypedValue.COMPLEX_UNIT_SP, (float) (dimen_details * (1 + (seekLabel.getProgress() - 5) * 0.1)));

            seekLabel.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                    seek3_progress.setText(getString(R.string.pref_List_FontMagnify_progress, String.valueOf(100 + (seekLabel.getProgress() - 5) * 10)));
                    event_details.setTextSize(TypedValue.COMPLEX_UNIT_SP, (float) (dimen_details * (1 + (seekLabel.getProgress() - 5) * 0.1)));
                }
                @Override
                public void onStartTrackingTouch(SeekBar seekBar) {}
                @Override
                public void onStopTrackingTouch(SeekBar seekBar) {}
            });
            UiTools.setupSeekBarButtons(view, seekLabel, R.id.btnLabelMinus, R.id.btnLabelPlus);

            //Размер: Дата события
            TextView seek4_label = view.findViewById(R.id.seek4_label);
            seek4_label.setText(getString(R.string.pref_List_FontMagnify_seek_date));

            SeekBar seekDate = view.findViewById(R.id.seekDate);
            seekDate.setProgress(eventsData.preferences_list_magnify_date + 5);

            TextView seek4_progress = view.findViewById(R.id.seek4_progress);
            seek4_progress.setText(getString(R.string.pref_List_FontMagnify_progress, String.valueOf(100 + (seekDate.getProgress() - 5) * 10)));

            TextView event_date = view.findViewById(R.id.entryDateTextView);
            event_date.setTextSize(TypedValue.COMPLEX_UNIT_SP, (float) (dimen_date * (1 + (seekDate.getProgress() - 5) * 0.1)));

            seekDate.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                    seek4_progress.setText(getString(R.string.pref_List_FontMagnify_progress, String.valueOf(100 + (seekDate.getProgress() - 5) * 10)));
                    event_date.setTextSize(TypedValue.COMPLEX_UNIT_SP, (float) (dimen_date * (1 + (seekDate.getProgress() - 5) * 0.1)));
                }
                @Override
                public void onStartTrackingTouch(SeekBar seekBar) {}
                @Override
                public void onStopTrackingTouch(SeekBar seekBar) {}
            });
            UiTools.setupSeekBarButtons(view, seekDate, R.id.btnDateMinus, R.id.btnDatePlus);

            //Размер: Возраст
            TextView seek5_label = view.findViewById(R.id.seek5_label);
            seek5_label.setText(getString(R.string.pref_List_FontMagnify_seek_age));

            SeekBar seekAge = view.findViewById(R.id.seekAge);
            seekAge.setProgress(eventsData.preferences_list_magnify_age + 5);

            TextView seek5_progress = view.findViewById(R.id.seek5_progress);
            seek5_progress.setText(getString(R.string.pref_List_FontMagnify_progress, String.valueOf(100 + (seekAge.getProgress() - 5) * 10)));

            TextView event_age = view.findViewById(R.id.entryDetailsCounter);
            event_age.setTextSize(TypedValue.COMPLEX_UNIT_SP, (float) (dimen_name * (1 + (seekAge.getProgress() - 5) * 0.1)));

            seekAge.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                    seek5_progress.setText(getString(R.string.pref_List_FontMagnify_progress, String.valueOf(100 + (seekAge.getProgress() - 5) * 10)));
                    event_age.setTextSize(TypedValue.COMPLEX_UNIT_SP, (float) (dimen_name * (1 + (seekAge.getProgress() - 5) * 0.1)));
                }
                @Override
                public void onStartTrackingTouch(SeekBar seekBar) {}
                @Override
                public void onStopTrackingTouch(SeekBar seekBar) {}
            });
            UiTools.setupSeekBarButtons(view, seekAge, R.id.btnAgeMinus, R.id.btnAgePlus);

            //Размер: Фото
            TextView seek6_label = view.findViewById(R.id.seek6_label);
            seek6_label.setText(getString(R.string.pref_List_FontMagnify_seek_photo));

            SeekBar seekPhoto = view.findViewById(R.id.seekPhoto);
            seekPhoto.setProgress(eventsData.preferences_list_magnify_photo + 5);

            TextView seek6_progress = view.findViewById(R.id.seek6_progress);
            seek6_progress.setText(getString(R.string.pref_List_FontMagnify_progress, String.valueOf(100 + (seekPhoto.getProgress() - 5) * 10)));

            if (photoEvent != null) {
                android.view.ViewGroup.LayoutParams paramsPhoto = photoEvent.getLayoutParams();
                int sizePhoto = ImageUtils.Dip2Px(getResources(), (int) (dimen_photo * (1 + eventsData.preferences_list_magnify_photo * 0.1)));
                paramsPhoto.width = sizePhoto;
                paramsPhoto.height = sizePhoto;
                photoEvent.setLayoutParams(paramsPhoto);
            }

            seekPhoto.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                    seek6_progress.setText(getString(R.string.pref_List_FontMagnify_progress, String.valueOf(100 + (seekPhoto.getProgress() - 5) * 10)));
                    if (photoEvent != null) {
                        android.view.ViewGroup.LayoutParams paramsPhoto = photoEvent.getLayoutParams();
                        int sizePhoto = ImageUtils.Dip2Px(getResources(), (int) (dimen_photo * (1 + (seekPhoto.getProgress() - 5) * 0.1)));
                        paramsPhoto.width = sizePhoto;
                        paramsPhoto.height = sizePhoto;
                        photoEvent.setLayoutParams(paramsPhoto);
                    }
                }
                @Override
                public void onStartTrackingTouch(SeekBar seekBar) {}
                @Override
                public void onStopTrackingTouch(SeekBar seekBar) {}
            });
            UiTools.setupSeekBarButtons(view, seekPhoto, R.id.btnPhotoMinus, R.id.btnPhotoPlus);

            dialog.setOnShowListener(arg0 -> {
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
                    eventsData.setPreferences_List_FontMagnify(
                            seekDistance.getProgress() - 5,
                            seekName.getProgress() - 5,
                            seekLabel.getProgress() - 5,
                            seekDate.getProgress() - 5,
                            seekAge.getProgress() - 5,
                            seekPhoto.getProgress() - 5
                    );
                    eventsData.savePreferences();
                    dialog.dismiss();
                });
                dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v -> {
                    seekDistance.setProgress(5);
                    seekName.setProgress(5);
                    seekLabel.setProgress(5);
                    seekDate.setProgress(5);
                    seekAge.setProgress(5);
                    seekPhoto.setProgress(5);
                });

            });

            dialog.show();

        } catch (Exception e) {
            Log.e(TAG, e.getMessage(), e);
            ToastExpander.showDebugMsg(this, StringUtils.getMethodName(3) + ": " + e);
        }
    }

    private void selectQuickAction() {

       try {

           List<String> menuTitles = new ArrayList<>();
           List<Integer> menuIds = new ArrayList<>();
           List<Integer> menuImages = new ArrayList<>();

           menuTitles.add(getString(R.string.pref_List_QuickAction_none));
           menuIds.add(0);
           menuImages.add(null);

           menuTitles.add(getString(R.string.menu_add_event));
           menuIds.add(Constants.MainMenu_AddEvent);
           menuImages.add(android.R.drawable.ic_menu_add);

           menuTitles.add(getString(R.string.menu_refresh));
           menuIds.add(Constants.MainMenu_Refresh);
           menuImages.add(android.R.drawable.ic_menu_rotate);

           menuTitles.add(getString(R.string.menu_settings));
           menuIds.add(Constants.MainMenu_Settings);
           menuImages.add(R.drawable.ic_sysbar_quicksettings);

           menuTitles.add(getString(R.string.menu_filter_events));
           menuIds.add(Constants.MainMenu_Filter);
           menuImages.add(android.R.drawable.ic_menu_view);

           if (eventsData.isFeatureEnabled(Constants.FEATURE_SELECT_SOURCES)) {
               menuTitles.add(getString(R.string.menu_events_sources));
               menuIds.add(Constants.MainMenu_EventsSources);
               menuImages.add(android.R.drawable.ic_menu_agenda);
           }

           menuTitles.add(getString(R.string.menu_events_types));
           menuIds.add(Constants.MainMenu_EventsTypes);
           menuImages.add(R.drawable.ic_menu_copy);

           if (eventsData.isFeatureEnabled(Constants.FEATURE_EDIT_LAYOUT)) {
               menuTitles.add(getString(R.string.menu_event_display_config));
               menuIds.add(Constants.MainMenu_CustomizeEventlayout);
               menuImages.add(R.drawable.ic_menu_friendslist);
           }

           if (eventsData.isFeatureEnabled(Constants.FEATURE_QUIZ)) {
               menuTitles.add(getString(R.string.menu_quiz));
               menuIds.add(Constants.MainMenu_Quiz);
               menuImages.add(android.R.drawable.ic_menu_compass);
           }

           ListAdapter adapter = new ImageSelectAdapter(this, menuTitles, menuImages, ImageSelectAdapter.Scale.SQUARED, ta);

           AlertDialog.Builder builder = new AlertDialog.Builder(new ContextThemeWrapper(this, ContactsEvents.getInstance().preferences_theme.themeDialog))
                   .setTitle(R.string.pref_List_QuickAction_title)
                   .setIcon(android.R.drawable.ic_menu_compass)
                   .setAdapter(adapter, null)
                   .setNegativeButton(R.string.button_cancel, (dialog, which) -> dialog.cancel())
                   .setCancelable(true);

           AlertDialog alertToShow = builder.create();

           ListView listView = alertToShow.getListView();
           listView.setItemsCanFocus(false);
           listView.setChoiceMode(ListView.CHOICE_MODE_SINGLE);

           listView.setOnItemClickListener((parent, view, position, id) -> {
               eventsData.preferences_list_quick_action = menuIds.get(position);
               eventsData.savePreferences();
               alertToShow.dismiss();
           });

           alertToShow.setOnShowListener(arg0 -> {
               alertToShow.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(ta.getColor(R.styleable.Theme_dialogButtonColor, 0));
               listView.setItemChecked(menuIds.indexOf(eventsData.preferences_list_quick_action), true);
           });

           alertToShow.requestWindowFeature(Window.FEATURE_NO_TITLE);
           alertToShow.show();

       } catch (Exception e) {
           Log.e(TAG, e.getMessage(), e);
           ToastExpander.showDebugMsg(this, StringUtils.getMethodName(3) + ": " + e);
       }
    }

    private void showPreferences() {

        try {

            StringBuilder sb = new StringBuilder();
            Map<String, ?> prefs = PreferenceManager.getDefaultSharedPreferences(this).getAll();
            SortedSet<String> keys = new TreeSet<>(prefs.keySet());
            for (String key : keys) {
                String prefType = "";
                if (eventsData.preferences_debug_on) {
                    if (prefs.get(key) instanceof String) {
                        prefType = Constants.PREF_TYPE_STRING;
                    } else if (prefs.get(key) instanceof Boolean) {
                        prefType = Constants.PREF_TYPE_BOOLEAN;
                    } else if (prefs.get(key) instanceof Integer) {
                        prefType = Constants.PREF_TYPE_INT;
                    } else if (prefs.get(key) instanceof Set) {
                        prefType = Constants.PREF_TYPE_SET;
                    }
                }

                sb.append(key)
                        .append(prefType)
                        .append(": ")
                        .append(prefs.get(key))
                        .append(Constants.HTML_BR);
            }

            AlertDialog.Builder builder = new AlertDialog.Builder(this)
                    .setTitle(R.string.msg_title_settings)
                    .setIcon(android.R.drawable.ic_menu_info_details)
                    .setMessage(HtmlCompat.fromHtml(sb.toString(), HtmlCompat.FROM_HTML_MODE_LEGACY))
                    .setPositiveButton(R.string.button_ok, (dialog, which) -> dialog.cancel());
            AlertDialog alertToShow = builder.create();

            //Этот блок для того, чтобы границы выделения текста были с прозрачным фоном
            Window window = alertToShow.getWindow();
            Context themeContext = new ContextThemeWrapper(this, ContactsEvents.getInstance().preferences_theme.themeDialog);
            int textColor = ImageUtils.resolveThemeColor(themeContext, android.R.attr.textColor);
            if (window != null) {
                int dialogBgColor = ImageUtils.resolveThemeColor(themeContext, android.R.attr.background);
                if (dialogBgColor != 0) {
                    window.setBackgroundDrawable(new ColorDrawable(dialogBgColor));
                }
            }

            alertToShow.setOnShowListener(arg0 -> {
                TextView messageView = alertToShow.findViewById(android.R.id.message);
                if (messageView != null) {
                    messageView.setTextSize(14);
                    messageView.setTextColor(textColor);
                    messageView.setTextIsSelectable(true);
                }

                try (TypedArray ta = this.getTheme().obtainStyledAttributes(R.styleable.Theme)) {
                    alertToShow.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(ta.getColor(R.styleable.Theme_dialogButtonColor, 0));
                }
            });
            alertToShow.requestWindowFeature(Window.FEATURE_NO_TITLE);
            alertToShow.show();

        } catch (Exception e) {
            Log.e(TAG, e.getMessage(), e);
            ToastExpander.showDebugMsg(this, StringUtils.getMethodName(3) + ": " + e);
        }
    }

    private enum ImportStage {
        selectFile, doClean, doImport
    }

    private void exportPreferences(Uri uri) {

        try {

            if (uri == null) {

                Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                intent.setType(ClipDescription.MIMETYPE_TEXT_PLAIN);
                intent.putExtra(Intent.EXTRA_TITLE,
                        getText(R.string.app_name)
                                + " "
                                + Objects.requireNonNull(eventsData.sdf_DDMMYYYYHHMM.get()).format(Calendar.getInstance().getTime())
                                + ".txt");
                intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION | Intent.FLAG_GRANT_PREFIX_URI_PERMISSION);
                try {
                    startActivityForResult(intent, Constants.RESULT_PICK_FILE_FOR_EXPORT_PREFERENCES);
                } catch (android.content.ActivityNotFoundException e) { /**/ }

            } else {

                ContentResolver contentResolver = getContentResolver();

                try (
                        OutputStream outputStream = contentResolver.openOutputStream(uri)
                ) {

                    final String prefix = "# ";
                    String sb = prefix + getText(R.string.app_name) + "\n"
                            + prefix + BuildConfig.VERSION_NAME + " (" + BuildConfig.VERSION_CODE + ")" + "\n"
                            + prefix + AppDateUtils.getDateTimePreferable(Calendar.getInstance().getTime(), eventsData.preferences_date_format, eventsData.getContext(), eventsData.currentLocale) + "\n"
                            + "\n";
                    int countExported = 0;

                    if (outputStream != null) {
                        outputStream.write(sb.getBytes(StandardCharsets.UTF_8));

                        eventsData.savePreferences();
                        Map<String, ?> prefs = PreferenceManager.getDefaultSharedPreferences(this).getAll();
                        SortedSet<String> keys = new TreeSet<>(prefs.keySet());

                        for (String key : keys) {
                            Object pref = prefs.get(key);
                            if (pref != null) {
                                String valueStr;
                                if (key.startsWith(Constants.WIDGET_TEMPLATES_PREFIX) && pref instanceof Set) {
                                    Set<?> stringSet = (Set<?>) pref;
                                    valueStr = "["
                                            + android.text.TextUtils.join(Constants.STRING_ETX, stringSet)
                                            + "]";
                                } else {
                                    valueStr = pref.toString();
                                }

                                String line = key + ": " + valueStr + "\n";
                                outputStream.write(line.getBytes(StandardCharsets.UTF_8));
                                countExported++;
                            }
                        }
                    }

                    if (countExported > 0) {
                        AlertDialog.Builder builder = new AlertDialog.Builder(new ContextThemeWrapper(this, ContactsEvents.getInstance().preferences_theme.themeDialog));
                        builder.setTitle(getString(R.string.msg_title_success));
                        builder.setIcon(android.R.drawable.ic_menu_set_as);
                        builder.setMessage(getString(R.string.pref_Tools_Preferences_Export_result, countExported));
                        builder.setPositiveButton(R.string.button_ok, (dialog, which) -> dialog.dismiss());
                        builder.setNegativeButton(R.string.button_open, (dialog, which) -> {
                            Intent intent = new Intent();
                            intent.setAction(Intent.ACTION_VIEW);
                            intent.setDataAndType(uri, ClipDescription.MIMETYPE_TEXT_PLAIN);
                            final int flags = Intent.FLAG_GRANT_READ_URI_PERMISSION;
                            intent.addFlags(flags);
                            dialog.dismiss();
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                                for (ResolveInfo resolveInfo : getPackageManager().queryIntentActivities(intent, PackageManager.MATCH_ALL)) {
                                    String packageName = resolveInfo.activityInfo.packageName;
                                    grantUriPermission(packageName, uri, flags);
                                }
                            }
                            try {
                                startActivity(intent);
                            } catch (ActivityNotFoundException e) { /**/ }
                        });
                        builder.setNeutralButton(R.string.button_share, (dialog, which) -> {
                            Intent intent = new Intent(Intent.ACTION_SEND).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                            intent.setType(ClipDescription.MIMETYPE_TEXT_PLAIN);
                            intent.putExtra(Intent.EXTRA_STREAM, uri);
                            Intent chooser = Intent.createChooser(intent, "");
                            List<ResolveInfo> resInfoList = this.getPackageManager().queryIntentActivities(chooser, PackageManager.MATCH_DEFAULT_ONLY);
                            for (ResolveInfo resolveInfo : resInfoList) {
                                String packageName = resolveInfo.activityInfo.packageName;
                                this.grantUriPermission(packageName, uri, Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_READ_URI_PERMISSION);
                            }
                            try {
                                startActivity(chooser);
                            } catch (ActivityNotFoundException e) { /**/ }
                        });
                        AlertDialog alertToShow = builder.create();
                        alertToShow.setOnShowListener(arg0 -> {
                            alertToShow.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(ta.getColor(R.styleable.Theme_dialogButtonColor, 0));
                            alertToShow.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(ta.getColor(R.styleable.Theme_dialogButtonColor, 0));
                            alertToShow.getButton(AlertDialog.BUTTON_NEUTRAL).setTextColor(ta.getColor(R.styleable.Theme_dialogButtonColor, 0));
                        });
                        alertToShow.requestWindowFeature(Window.FEATURE_NO_TITLE);
                        alertToShow.show();
                    }

                } catch (java.lang.SecurityException se) {
                    ToastExpander.showDebugMsg(this, getResources().getText(R.string.msg_file_open_error) + DeviceTools.getPath(this, uri));
                }

            }

        } catch (Exception e) {
            Log.e(TAG, e.getMessage(), e);
            ToastExpander.showDebugMsg(this, StringUtils.getMethodName(3) + ": " + e);
        }
    }

    private void importPreferences(ImportStage stage, Uri uri) {

        try {

            if (stage == ImportStage.selectFile) {

                Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                intent.setType("*/*");
                try {
                    startActivityForResult(intent, Constants.RESULT_PICK_FILE_FOR_IMPORT_PREFERENCES);
                } catch (ActivityNotFoundException e) { /**/ }

            } else if (stage == ImportStage.doClean) {

                String[] prefsArray = StringUtils.readFileToString(uri.toString(), "\n", eventsData.getContext(), eventsData.getResources()).split("\n");
                if (prefsArray[0].isEmpty()) {
                    ToastExpander.showDebugMsg(this, getString(R.string.msg_file_open_error) + uri.getPath());
                    return;
                }

                int countPreferencesToImport = 0;
                for (String prefLine: prefsArray) {
                    String[] pref = prefLine.trim().split(": ", -1);
                    if (!pref[0].isEmpty() && !pref[0].startsWith(Constants.STRING_HASH) && pref.length == 2)  countPreferencesToImport++;
                }
                SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(this);
                Map<String, ?> prefs = preferences.getAll();

                if (countPreferencesToImport != prefs.size()) {
                    //Надо спросить, не хотят ли почистить настройки

                    AlertDialog.Builder builder = new AlertDialog.Builder(new ContextThemeWrapper(this, ContactsEvents.getInstance().preferences_theme.themeDialog));
                    builder.setTitle(getString(R.string.msg_title_confirmation));
                    builder.setIcon(android.R.drawable.ic_menu_help);
                    builder.setMessage(getString(R.string.msg_prefs_import_prefs_clear_confirmation));
                    builder.setPositiveButton(R.string.button_yes, (dialog, which) -> {
                        SharedPreferences.Editor editor = preferences.edit();
                        editor.clear();
                        if (editor.commit()) {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                NotificationManager notificationManager = getSystemService(NotificationManager.class);
                                for (NotificationChannel channel: notificationManager.getNotificationChannels()) {
                                    notificationManager.deleteNotificationChannel(channel.getId());
                                }
                            }

                            importPreferences(ImportStage.doImport, uri);
                        }
                    });
                    builder.setNegativeButton(R.string.button_no, (dialog, which) -> importPreferences(ImportStage.doImport, uri));
                    AlertDialog alertToShow = builder.create();
                    alertToShow.setOnShowListener(arg0 -> {
                        alertToShow.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(ta.getColor(R.styleable.Theme_dialogButtonColor, 0));
                        alertToShow.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(ta.getColor(R.styleable.Theme_dialogButtonColor, 0));
                    });
                    alertToShow.requestWindowFeature(Window.FEATURE_NO_TITLE);
                    alertToShow.show();

                } else {
                    importPreferences(ImportStage.doImport, uri);
                }

            } else if (stage == ImportStage.doImport && uri != null) {

                String[] prefsArray = StringUtils.readFileToString(uri.toString(), "\n", eventsData.getContext(), eventsData.getResources()).split("\n");
                if (prefsArray[0].isEmpty()) {
                    ToastExpander.showDebugMsg(this, getString(R.string.msg_file_open_error) + uri.getPath());
                    return;
                }

                int countSuccess = 0;
                int countErrors = 0;
                ArrayList<String> errors = new ArrayList<>();

                SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(this);
                SharedPreferences.Editor editor = preferences.edit();
                skipSharedPreferenceChangedEvent = true;

                ArrayList<String> listIntegers = new ArrayList<>(Arrays.asList(
                        getString(R.string.pref_Events_Scope),
                        getString(R.string.pref_IconPack_key),
                        getString(R.string.pref_List_Color_EventJubilee_key),
                        getString(R.string.pref_List_Color_EventSoon_key),
                        getString(R.string.pref_List_Color_EventToday_key),
                        getString(R.string.pref_List_FontMagnify_Age_key),
                        getString(R.string.pref_List_FontMagnify_Date_key),
                        getString(R.string.pref_List_FontMagnify_Details_key),
                        getString(R.string.pref_List_FontMagnify_Distance_key),
                        getString(R.string.pref_List_FontMagnify_Name_key),
                        getString(R.string.pref_List_FontMagnify_Photo_key),
                        getString(R.string.pref_List_QuickAction_key),
                        getString(R.string.pref_LocalEvents_PhotoSize_key),
                        getString(R.string.pref_Notifications2_ChannelID),
                        getString(R.string.pref_Notifications_ChannelID),
                        getString(R.string.pref_Widgets_Color_EventCaption_key),
                        getString(R.string.pref_Widgets_Color_EventFar_key),
                        getString(R.string.pref_Widgets_Color_EventSoon_key),
                        getString(R.string.pref_Widgets_Color_EventToday_key),
                        getString(R.string.pref_Widgets_Color_WidgetCaption_key)
                ));

                ArrayList<String> listBooleans = new ArrayList<>(Arrays.asList(
                        getString(R.string.pref_CustomEvents_Anniversary_UseInternal_key),
                        getString(R.string.pref_CustomEvents_Birthday_Calendars_UseYear_key),
                        getString(R.string.pref_CustomEvents_Birthday_UseInternal_key),
                        getString(R.string.pref_CustomEvents_Other_Calendars_UseYear_key),
                        getString(R.string.pref_CustomEvents_Crowning_UseInternal_key),
                        getString(R.string.pref_CustomEvents_Custom1_UseYear_key),
                        getString(R.string.pref_CustomEvents_Custom2_UseYear_key),
                        getString(R.string.pref_CustomEvents_Custom3_UseYear_key),
                        getString(R.string.pref_CustomEvents_Custom4_UseYear_key),
                        getString(R.string.pref_CustomEvents_Custom5_UseYear_key),
                        getString(R.string.pref_CustomEvents_Death_UseInternal_key),
                        getString(R.string.pref_CustomEvents_NameDay_UseInternal_key),
                        getString(R.string.pref_Help_Debug_On_key),
                        getString(R.string.pref_Help_InfoMsg_On_key),
                        getString(R.string.pref_List_FastScroll_key),
                        getString(R.string.pref_MenuStyle_key)
                ));

                ArrayList<String> listStrings = new ArrayList<>(Arrays.asList(
                        getString(R.string.pref_Colors_Recent_key),
                        getString(R.string.pref_CustomEvents_Anniversary_Labels_key),
                        getString(R.string.pref_CustomEvents_Birthday_Calendars_Rules_key),
                        getString(R.string.pref_CustomEvents_Birthday_Labels_key),
                        getString(R.string.pref_CustomEvents_Crowning_Labels_key),
                        getString(R.string.pref_CustomEvents_Custom1_Caption_key),
                        getString(R.string.pref_CustomEvents_Custom1_Labels_key),
                        getString(R.string.pref_CustomEvents_Custom2_Caption_key),
                        getString(R.string.pref_CustomEvents_Custom2_Labels_key),
                        getString(R.string.pref_CustomEvents_Custom3_Caption_key),
                        getString(R.string.pref_CustomEvents_Custom3_Labels_key),
                        getString(R.string.pref_CustomEvents_Custom4_Caption_key),
                        getString(R.string.pref_CustomEvents_Custom4_Labels_key),
                        getString(R.string.pref_CustomEvents_Custom5_Caption_key),
                        getString(R.string.pref_CustomEvents_Custom5_Labels_key),
                        getString(R.string.pref_CustomEvents_Death_Labels_key),
                        getString(R.string.pref_CustomEvents_Fact_Caption_key),
                        getString(R.string.pref_CustomEvents_Holiday_Labels_key),
                        getString(R.string.pref_CustomEvents_NameDay_Labels_key),
                        getString(R.string.pref_CustomEvents_Other_Labels_key),
                        getString(R.string.pref_CustomEvents_Rules_Calendars_NameFormat_key),
                        getString(R.string.pref_CustomEvents_Rules_LocalFiles_NameFormat_key),
                        getString(R.string.pref_CustomEvents_Rules_Unrecognized_key),
                        getString(R.string.pref_Facts_Recent_key),
                        getString(R.string.pref_Female_Names_key),
                        getString(R.string.pref_Icon_key),
                        getString(R.string.pref_Language_key),
                        getString(R.string.pref_List_CustomCaption_key),
                        getString(R.string.pref_List_CustomTodayEventCaption_key),
                        getString(R.string.pref_List_DateFormat_key),
                        getString(R.string.pref_List_Filling_key),
                        getString(R.string.pref_List_Jubilee_Algorithm_key),
                        getString(R.string.pref_List_Margin_key),
                        getString(R.string.pref_List_TopPadding_key),
                        getString(R.string.pref_List_NameFormat_key),
                        getString(R.string.pref_List_OnClick_key),
                        getString(R.string.pref_List_PhotoStyle_key),
                        getString(R.string.pref_List_PrevEvents_key),
                        getString(R.string.pref_List_PrevEvents_key),
                        getString(R.string.pref_List_SadPhoto_key),
                        getString(R.string.pref_List_SearchDepth_key),
                        getString(R.string.pref_List_Style_key),
                        getString(R.string.pref_Male_Names_key),
                        getString(R.string.pref_Notifications2_AlarmHour_key),
                        getString(R.string.pref_Notifications2_AlarmMinute_key),
                        getString(R.string.pref_Notifications2_FactEvents_Count_key),
                        getString(R.string.pref_Notifications2_OnClick_key),
                        getString(R.string.pref_Notifications2_Priority_key),
                        getString(R.string.pref_Notifications2_Ringtone_key),
                        getString(R.string.pref_Notifications2_Type_key),
                        getString(R.string.pref_Notifications2_SmallIconsStyle_key),
                        getString(R.string.pref_Notifications_AlarmHour_key),
                        getString(R.string.pref_Notifications_AlarmMinute_key),
                        getString(R.string.pref_Notifications_FactEvents_Count_key),
                        getString(R.string.pref_Notifications_OnClick_key),
                        getString(R.string.pref_Notifications_Priority_key),
                        getString(R.string.pref_Notifications_Ringtone_key),
                        getString(R.string.pref_Notifications_Type_key),
                        getString(R.string.pref_Notifications_SmallIconsStyle_key),
                        getString(R.string.pref_Quiz_Difficulty_key),
                        getString(R.string.pref_Quiz_AutoNext_key),
                        getString(R.string.pref_Theme_key),
                        getString(R.string.pref_VersionCode_LastRun),
                        getString(R.string.pref_Version_LastRun),
                        getString(R.string.pref_Widgets_BottomInfo2nd_key),
                        getString(R.string.pref_Widgets_BottomInfo_key),
                        getString(R.string.pref_Widgets_Days_EventSoon_key),
                        getString(R.string.pref_Widgets_OnClick_key),
                        getString(R.string.pref_Widgets_UpdateInterval_key)
                ));

                ArrayList<String> listSets = new ArrayList<>(Arrays.asList(
                        getString(R.string.pref_Accounts_key),
                        getString(R.string.pref_CustomEvents_Birthday_LocalFiles_key),
                        getString(R.string.pref_CustomEvents_Other_LocalFiles_key),
                        getString(R.string.pref_CustomEvents_Holiday_LocalFiles_key),
                        getString(R.string.pref_CustomEvents_Fact_LocalFiles_key),
                        getString(R.string.pref_CustomEvents_MultiType_LocalFiles_key),
                        getString(R.string.pref_CustomEvents_Birthday_Calendars_key),
                        getString(R.string.pref_CustomEvents_Other_Calendars_key),
                        getString(R.string.pref_CustomEvents_Other_Embedded_key),
                        getString(R.string.pref_CustomEvents_Holiday_Calendars_key),
                        getString(R.string.pref_CustomEvents_MultiType_Calendars_key),
                        getString(R.string.pref_CustomEvents_Holiday_Other_Ids_key),
                        getString(R.string.pref_CustomEvents_Holiday_Public_Ids_key),
                        getString(R.string.pref_CustomEvents_Fact_Bundled_Ids_key),
                        getString(R.string.pref_DaysInfo_key),
                        getString(R.string.pref_EnabledFeatures_key),
                        getString(R.string.pref_List_Events_key),
                        getString(R.string.pref_EventType_Icons_key),
                        getString(R.string.pref_EventType_Emojis_key),
                        getString(R.string.pref_EventsWithoutYear_key),
                        getString(R.string.pref_Events_Hidden_key),
                        getString(R.string.pref_Events_Hidden_rawIds_key),
                        getString(R.string.pref_Events_Favorite_key),
                        getString(R.string.pref_Events_Favorite_rawIds_key),
                        getString(R.string.pref_List_EventInfo_key),
                        getString(R.string.pref_List_EventInfo_Config_key),
                        getString(R.string.pref_List_EventSources_key),
                        getString(R.string.pref_List_AgeFormat_key),
                        getString(R.string.pref_MergedID_key),
                        getString(R.string.pref_MergedRawID_key),
                        getString(R.string.pref_Notifications_Days_key),
                        getString(R.string.pref_Notifications2_Days_key),
                        getString(R.string.pref_Notifications_Events_key),
                        getString(R.string.pref_Notifications2_Events_key),
                        getString(R.string.pref_Notifications_EventInfo_key),
                        getString(R.string.pref_Notifications2_EventInfo_key),
                        getString(R.string.pref_Notifications_QuickActions_key),
                        getString(R.string.pref_Notifications2_QuickActions_key),
                        getString(R.string.pref_Notifications_EventSources_key),
                        getString(R.string.pref_Notifications2_EventSources_key),
                        getString(R.string.pref_Events_Silent_key),
                        getString(R.string.pref_Events_Silent_rawIds_key),
                        getString(R.string.pref_Quiz_EventSources_key),
                        getString(R.string.pref_Quiz_Questions_key),
                        getString(R.string.pref_xDaysEvents_key),
                        getString(R.string.pref_Widgets_EventInfo_key),
                        Constants.WIDGET_TEMPLATES_PREFIX + Constants.WIDGET_TYPE_CALENDAR,
                        Constants.WIDGET_TEMPLATES_PREFIX + Constants.WIDGET_TYPE_LIST,
                        Constants.WIDGET_TEMPLATES_PREFIX + Constants.WIDGET_TYPE_PHOTO_LIST,
                        Constants.WIDGET_TEMPLATES_PREFIX + Constants.WIDGET_TYPE_2X2,
                        Constants.WIDGET_TEMPLATES_PREFIX + Constants.WIDGET_TYPE_4X1,
                        Constants.WIDGET_TEMPLATES_PREFIX + Constants.WIDGET_TYPE_5X1
                ));

                ArrayList<String> listLongs = new ArrayList<>(Arrays.asList(
                        getString(R.string.pref_Notifications_LastNotify),
                        getString(R.string.pref_Notifications2_LastNotify)
                ));

                for (String prefLine: prefsArray) {
                    try {
                        int indColon = prefLine.indexOf(":");
                        if (indColon == -1) continue;
                        String[] pref = new String[2];
                        pref[0] = prefLine.substring(0, indColon).trim();
                        if (pref[0].isEmpty() || pref[0].startsWith(Constants.STRING_HASH))
                            continue;
                        pref[1] = prefLine.substring(indColon + 1).trim();
                        if (listIntegers.contains(pref[0])) { // Integers

                            Integer valInt = null;
                            try {
                                valInt = Integer.parseInt(pref[1]);
                            } catch (NumberFormatException e) {
                                countErrors++;
                                errors.add(getString(R.string.msg_prefs_import_error, prefLine));
                            }
                            if (valInt != null) {
                                editor.putInt(pref[0], valInt);
                                countSuccess++;
                            }

                        } else if (listBooleans.contains(pref[0])) { // Booleans

                            Boolean valBoolean = null;
                            try {
                                valBoolean = Boolean.parseBoolean(pref[1]);
                            } catch (NumberFormatException e) {
                                countErrors++;
                                errors.add(getString(R.string.msg_prefs_import_error, prefLine));
                            }
                            if (valBoolean != null) {
                                editor.putBoolean(pref[0], valBoolean);
                                countSuccess++;
                            }

                        } else if (listSets.contains(pref[0])) { // Sets

                            Set<String> valSet = null;
                            int brake1 = pref[1].indexOf("[");
                            int brake2 = pref[1].lastIndexOf("]");
                            if (brake1 != -1 && brake2 != -1) {
                                String[] values;
                                if (pref[1].contains(Constants.STRING_ETX)) {
                                    values = pref[1].substring(brake1 + 1, brake2).split(Constants.STRING_ETX, -1);
                                } else {
                                    values = pref[1].substring(brake1 + 1, brake2).split(", ", -1);
                                }
                                valSet = new HashSet<>();
                                for (String value : values) {
                                    final String valueTrimmed = value.trim();
                                    if (!valueTrimmed.isEmpty()) valSet.add(valueTrimmed);
                                }
                            }

                            if (valSet == null) {
                                countErrors++;
                                errors.add(getString(R.string.msg_prefs_import_error, prefLine));
                            } else {
                                editor.putStringSet(pref[0], valSet);
                                countSuccess++;
                            }

                        } else if (listStrings.contains(pref[0]) || pref[0].startsWith(getString(R.string.widget_config_PrefName))) { // Strings

                            editor.putString(pref[0], pref[1]);
                            countSuccess++;

                        } else if (listLongs.contains(pref[0])) { // Longs

                            Long valLong = null;
                            try {
                                valLong = Long.parseLong(pref[1]);
                            } catch (NumberFormatException e) {
                                countErrors++;
                                errors.add(getString(R.string.msg_prefs_import_error, prefLine));
                            }
                            if (valLong != null) {
                                editor.putLong(pref[0], valLong);
                                countSuccess++;
                            }

                        } else {

                            countErrors++;
                            errors.add(getString(R.string.msg_prefs_import_unknown, prefLine));

                        }
                    } catch (Exception e) {
                        countErrors++;
                        errors.add(getString(R.string.msg_prefs_import_error, prefLine + "\n" + e));
                    }
                }

                if (countSuccess > 0) {
                    if (editor.commit()) {
                        eventsData.setAppIcon();
                        eventsData.needUpdateEventList = true;
                    }
                }

                if (!errors.isEmpty()) {
                    StringBuilder errorMessage = new StringBuilder();
                    for (String error : errors) {
                        errorMessage.append(error).append("\n");
                    }

                    AlertDialog.Builder builder = new AlertDialog.Builder(new ContextThemeWrapper(this, ContactsEvents.getInstance().preferences_theme.themeDialog));
                    builder.setTitle(getString(R.string.pref_Tools_Preferences_Import_result, countSuccess, countErrors));
                    builder.setIcon(android.R.drawable.ic_menu_info_details);
                    builder.setMessage(errorMessage.toString());
                    builder.setPositiveButton(R.string.button_ok, (dialog, which) -> {
                        dialog.dismiss();
                        Intent intent = getIntent();
                        finish();
                        startActivity(intent);
                    });
                    builder.setCancelable(false);
                    AlertDialog alertToShow = builder.create();
                    alertToShow.setOnShowListener(arg0 -> alertToShow.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(ta.getColor(R.styleable.Theme_dialogButtonColor, 0)));
                    alertToShow.requestWindowFeature(Window.FEATURE_NO_TITLE);
                    alertToShow.show();
                } else {
                    android.widget.Toast.makeText(
                            getApplicationContext(),
                            getString(R.string.pref_Tools_Preferences_Import_result, countSuccess, countErrors),
                            android.widget.Toast.LENGTH_LONG
                    ).show();

                    Intent intent = getIntent();
                    finish();
                    startActivity(intent);
                }
            }

        } catch (Exception e) {
            Log.e(TAG, e.getMessage(), e);
            ToastExpander.showDebugMsg(this, StringUtils.getMethodName(3) + ": " + e);
        } finally {
            skipSharedPreferenceChangedEvent = false;
        }
    }

    private void exportLocalEvents(Uri uri) {

        try {

            if (uri == null) {

                Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                intent.setType(ClipDescription.MIMETYPE_TEXT_PLAIN);
                intent.putExtra(Intent.EXTRA_TITLE,
                        getString(R.string.msg_title_local_events)
                                + new SimpleDateFormat(Constants.DATE_YY_MM_DD_HH_MM, Locale.US).format(eventsData.getToday().getTime())
                                + ".txt");
                intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION | Intent.FLAG_GRANT_PREFIX_URI_PERMISSION);
                try {
                    startActivityForResult(intent, Constants.RESULT_PICK_FILE_FOR_BACKUP_LOCAL_EVENTS);
                } catch (android.content.ActivityNotFoundException e) { /**/ }

            } else {

                ContentResolver contentResolver = getContentResolver();

                try (
                        OutputStream outputStream = contentResolver.openOutputStream(uri)
                ) {

                    final String prefix = "# ";
                    String sb = prefix + getText(R.string.app_name) + "\n"
                            + prefix + BuildConfig.VERSION_NAME + " (" + BuildConfig.VERSION_CODE + ")" + "\n"
                            + prefix + AppDateUtils.getDateTimePreferable(eventsData.getToday().getTime(), eventsData.preferences_date_format, eventsData.getContext(), eventsData.currentLocale) + "\n"
                            + "\n";
                    int countExported = 0;

                    if (outputStream != null) {
                        outputStream.write(sb.getBytes(StandardCharsets.UTF_8));

                        SharedPreferences preferences = getSharedPreferences(Constants.LocalEventsFilename, Context.MODE_PRIVATE);
                        Map<String, ?> prefs = preferences.getAll();

                        for (String eventId : prefs.keySet()) {
                            Object pref = prefs.get(eventId);
                            if (pref != null) {
                                outputStream.write(pref.toString()
                                        .replace("\n", "\t")
                                        .replace(Constants.STRING_EOT, "|")
                                        .concat("\n")
                                        .getBytes(StandardCharsets.UTF_8)
                                );
                                countExported++;
                            }
                        }
                    }

                    if (countExported > 0) {
                        AlertDialog.Builder builder = new AlertDialog.Builder(new ContextThemeWrapper(this, ContactsEvents.getInstance().preferences_theme.themeDialog));
                        builder.setTitle(getString(R.string.msg_title_success));
                        builder.setIcon(android.R.drawable.ic_menu_set_as);
                        builder.setMessage(getString(R.string.pref_Tools_LocalEvents_Export_result, countExported));
                        builder.setPositiveButton(R.string.button_ok, (dialog, which) -> dialog.dismiss());
                        builder.setNegativeButton(R.string.button_open, (dialog, which) -> {
                            Intent intent = new Intent();
                            intent.setAction(Intent.ACTION_VIEW);
                            intent.setDataAndType(uri, ClipDescription.MIMETYPE_TEXT_PLAIN);
                            final int flags = Intent.FLAG_GRANT_READ_URI_PERMISSION;
                            intent.addFlags(flags);
                            dialog.dismiss();
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                                for (ResolveInfo resolveInfo : getPackageManager().queryIntentActivities(intent, PackageManager.MATCH_ALL)) {
                                    String packageName = resolveInfo.activityInfo.packageName;
                                    grantUriPermission(packageName, uri, flags);
                                }
                            }
                            try {
                                startActivity(intent);
                            } catch (ActivityNotFoundException e) { /**/ }
                        });
                        builder.setNeutralButton(R.string.button_share, (dialog, which) -> {
                            Intent intent = new Intent(Intent.ACTION_SEND).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                            intent.setType(ClipDescription.MIMETYPE_TEXT_PLAIN);
                            intent.putExtra(Intent.EXTRA_STREAM, uri);
                            Intent chooser = Intent.createChooser(intent, "");
                            List<ResolveInfo> resInfoList = this.getPackageManager().queryIntentActivities(chooser, PackageManager.MATCH_DEFAULT_ONLY);
                            for (ResolveInfo resolveInfo : resInfoList) {
                                String packageName = resolveInfo.activityInfo.packageName;
                                this.grantUriPermission(packageName, uri, Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_READ_URI_PERMISSION);
                            }
                            try {
                                startActivity(chooser);
                            } catch (ActivityNotFoundException e) { /**/ }
                        });
                        AlertDialog alertToShow = builder.create();
                        alertToShow.setOnShowListener(arg0 -> {
                            alertToShow.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(ta.getColor(R.styleable.Theme_dialogButtonColor, 0));
                            alertToShow.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(ta.getColor(R.styleable.Theme_dialogButtonColor, 0));
                            alertToShow.getButton(AlertDialog.BUTTON_NEUTRAL).setTextColor(ta.getColor(R.styleable.Theme_dialogButtonColor, 0));
                        });
                        alertToShow.requestWindowFeature(Window.FEATURE_NO_TITLE);
                        alertToShow.show();
                    }

                } catch (java.lang.SecurityException se) {
                    ToastExpander.showDebugMsg(this, getResources().getText(R.string.msg_file_open_error) + DeviceTools.getPath(this, uri));
                }

            }

        } catch (Exception e) {
            Log.e(TAG, e.getMessage(), e);
            ToastExpander.showDebugMsg(this, StringUtils.getMethodName(3) + ": " + e);
        }
    }

    /** Восстановление локальных событий из резервной копии
     * @param stage Стадия { {@code @ImportStage} }
     * @param uri Выбранный файл на предыдущей стадии
     */
    @SuppressLint("ApplySharedPref")
    private void importLocalEvents(ImportStage stage, Uri uri) {

        try {

            if (stage == ImportStage.selectFile) {

                Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                intent.setType("*/*");
                try {
                    startActivityForResult(intent, Constants.RESULT_PICK_FILE_FOR_RESTORE_LOCAL_EVENTS);
                } catch (ActivityNotFoundException e) { /**/ }

            } else if (stage == ImportStage.doClean) {

                String[] prefsArray = StringUtils.readFileToString(uri.toString(), "\n", eventsData.getContext(), eventsData.getResources()).split("\n");
                if (prefsArray[0].isEmpty()) {
                    ToastExpander.showDebugMsg(this, getString(R.string.msg_file_open_error) + uri.getPath());
                    return;
                }

                SharedPreferences preferences = getSharedPreferences(Constants.LocalEventsFilename, Context.MODE_PRIVATE);
                Map<String, ?> prefs = preferences.getAll();

                if (!prefs.isEmpty()) {

                    //Надо спросить, не хотят ли почистить настройки
                    AlertDialog.Builder builder = new AlertDialog.Builder(new ContextThemeWrapper(this, ContactsEvents.getInstance().preferences_theme.themeDialog));
                    builder.setTitle(getString(R.string.msg_title_confirmation));
                    builder.setIcon(android.R.drawable.ic_menu_help);
                    builder.setMessage(getString(R.string.msg_prefs_import_events_clear_confirmation));
                    builder.setPositiveButton(R.string.button_yes, (dialog, which) -> {
                        SharedPreferences.Editor editor = preferences.edit();
                        editor.clear().commit();
                        importLocalEvents(ImportStage.doImport, uri);
                    });
                    builder.setNegativeButton(R.string.button_no, (dialog, which) -> importLocalEvents(ImportStage.doImport, uri));
                    AlertDialog alertToShow = builder.create();
                    alertToShow.setOnShowListener(arg0 -> {
                        alertToShow.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(ta.getColor(R.styleable.Theme_dialogButtonColor, 0));
                        alertToShow.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(ta.getColor(R.styleable.Theme_dialogButtonColor, 0));
                    });
                    alertToShow.requestWindowFeature(Window.FEATURE_NO_TITLE);
                    alertToShow.show();

                } else {
                    importLocalEvents(ImportStage.doImport, uri);
                }

            } else if (stage == ImportStage.doImport && uri != null) {

                String[] eventsArray = StringUtils.readFileToString(uri.toString(), "\n", eventsData.getContext(), eventsData.getResources()).split("\n");
                if (eventsArray[0].isEmpty()) {
                    ToastExpander.showDebugMsg(this, getString(R.string.msg_file_open_error) + uri.getPath());
                    return;
                }

                int countSuccess = 0;
                int countSkip = 0;
                int countError = 0;

                SharedPreferences preferences = getSharedPreferences(Constants.LocalEventsFilename, Context.MODE_PRIVATE);
                SharedPreferences.Editor editor = preferences.edit();

                for (String eventLine: eventsArray) {
                    if (eventLine != null) {
                        //String eventString = eventLine.replaceAll(Constants.REGEX_BAR, Constants.STRING_EOT);
                        String eventString = eventLine
                                .replace("\t", "\n")
                                .replace("|", Constants.STRING_EOT);

                        if (!eventString.isEmpty() && !eventString.startsWith(Constants.STRING_HASH) && !eventLine.startsWith("//")) {
                            String[] singleEventArray = eventString.split(Constants.STRING_EOT, -1);
                            if (singleEventArray.length == ContactsEvents.Position_attrAmount) {
                                String eventId = null;
                                try {
                                    eventId = String.valueOf(singleEventArray[ContactsEvents.Position_eventID]);
                                } catch (Exception ignored) { /**/ }
                                if (eventId != null) {
                                    editor.putString(eventId, eventString);
                                    countSuccess++;
                                } else {
                                    countSkip++;
                                }
                            } else {
                                countError++;
                            }
                        }
                    }
                }

                android.widget.Toast.makeText(
                        getApplicationContext(),
                        getString(R.string.pref_Tools_LocalEvents_Restore_result, countSuccess, countSkip, countError),
                        android.widget.Toast.LENGTH_LONG
                ).show();
                if (countSuccess > 0) {
                    if (editor.commit()) {
                        eventsData.needUpdateEventList = true;
                    }
                }
                Intent intent = getIntent();
                finish();
                startActivity(intent);
            }

        } catch (Exception e) {
            Log.e(TAG, e.getMessage(), e);
            ToastExpander.showDebugMsg(this, StringUtils.getMethodName(3) + ": " + e);
        } finally {
            skipSharedPreferenceChangedEvent = false;
        }
    }

    private void clearLocalEvents() {

        try {

            AlertDialog.Builder builder = new AlertDialog.Builder(new ContextThemeWrapper(this, ContactsEvents.getInstance().preferences_theme.themeDialog));
            builder.setTitle(getString(R.string.msg_title_confirmation));
            builder.setIcon(android.R.drawable.ic_menu_help);
            builder.setMessage(getString(R.string.msg_prefs_local_events_clear_confirmation));
            builder.setPositiveButton(R.string.button_yes, (dialog, which) -> {
                SharedPreferences preferences = getSharedPreferences(Constants.LocalEventsFilename, Context.MODE_PRIVATE);
                SharedPreferences.Editor editor = preferences.edit();
                editor.clear().apply();
                eventsData.statLocalEventCount = 0;
                eventsData.needUpdateEventList = true;
                updateVisibility();
            });
            builder.setNegativeButton(R.string.button_no, (dialog, which) -> dialog.dismiss());
            AlertDialog alertToShow = builder.create();
            alertToShow.setOnShowListener(arg0 -> {
                alertToShow.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(ta.getColor(R.styleable.Theme_dialogButtonColor, 0));
                alertToShow.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(ta.getColor(R.styleable.Theme_dialogButtonColor, 0));
            });
            alertToShow.requestWindowFeature(Window.FEATURE_NO_TITLE);
            alertToShow.show();

        } catch (Exception e) {
            Log.e(TAG, e.getMessage(), e);
            ToastExpander.showDebugMsg(this, StringUtils.getMethodName(3) + ": " + e);
        }

    }

    private void showLocalEvents() {

        try {

            SharedPreferences preferences = this.getSharedPreferences(Constants.LocalEventsFilename, Context.MODE_PRIVATE);
            Map<String, ?> prefs = preferences.getAll();
            StringBuilder sb = new StringBuilder();

            for (String eventId: prefs.keySet()) {
                if (prefs.get(eventId) instanceof String) {
                    String eventDataString = (String) prefs.get(eventId);
                    if (eventDataString != null) {
                        TreeMap<Integer, String> eventData = eventsData.getEventData(eventDataString);
                        String eventPhoto = eventData.get(ContactsEvents.Position_photo);
                        if (eventPhoto != null && !eventPhoto.isEmpty()) {
                            eventData.put(ContactsEvents.Position_photo, getString(R.string.event_photo_details, eventPhoto.length()));
                        }
                        eventDataString = eventsData.getEventData(eventData);
                        sb.append(Constants.HTML_BOLD_START).append(eventId).append(Constants.HTML_BOLD_END)
                                .append(": ")
                                .append(eventDataString.replace(Constants.STRING_EOT, ", "))
                                .append(Constants.HTML_BR).append(Constants.HTML_BR);
                    }
                }
            }

            Spanned eventsData = HtmlCompat.fromHtml(sb.toString(), HtmlCompat.FROM_HTML_MODE_LEGACY);
            AlertDialog.Builder builder = new AlertDialog.Builder(new ContextThemeWrapper(this, ContactsEvents.getInstance().preferences_theme.themeDialog));
            builder.setTitle(R.string.msg_title_local_events);
            builder.setIcon(android.R.drawable.ic_menu_info_details);
            builder.setMessage(eventsData);
            builder.setPositiveButton(R.string.button_ok, (dialog, which) -> dialog.cancel());
            builder.setNeutralButton(R.string.button_share, (dialog, which) -> {
                Intent intent = new Intent(Intent.ACTION_SEND);
                intent.setType(ClipDescription.MIMETYPE_TEXT_PLAIN);
                intent.putExtra(Intent.EXTRA_TEXT, eventsData.toString());
                startActivity(Intent.createChooser(intent, null));
            });
            AlertDialog alertToShow = builder.create();
            alertToShow.setOnShowListener(arg0 -> {
                try (TypedArray ta = this.getTheme().obtainStyledAttributes(R.styleable.Theme)) {
                    alertToShow.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(ta.getColor(R.styleable.Theme_dialogButtonColor, 0));
                }
            });
            alertToShow.requestWindowFeature(Window.FEATURE_NO_TITLE);
            alertToShow.show();
            TextView textView = alertToShow.findViewById(android.R.id.message);
            if (textView != null) textView.setTextSize(11);

        } catch (Exception e) {
            Log.e(TAG, e.getMessage(), e);
            ToastExpander.showDebugMsg(this, StringUtils.getMethodName(3) + ": " + e);
        }
    }

    private void selectEventSources(String eventConsumer) {
        try {

            final ContactsEvents.EventSources eventSources = eventsData.new EventSources();
            eventSources.loadEventSources(eventConsumer);

            if (eventConsumer.equals(getString(R.string.pref_List_EventSources_key))) {
                eventsData.selectEventSources(eventSources, new ArrayList<>(eventsData.preferences_list_EventSources),
                        this, selectedSources -> {
                            eventsData.preferences_list_EventSources.clear();
                            eventsData.preferences_list_EventSources.addAll(selectedSources);
                            eventsData.savePreferences();
                            setSummaryForEventSources(R.string.pref_List_EventSources_key, R.string.pref_List_EventSources_description);
                        });
            } else if (eventConsumer.equals(getString(R.string.pref_Notifications_EventSources_key))) {
                eventsData.selectEventSources(eventSources, new ArrayList<>(eventsData.preferences_notifications_sources),
                        this, selectedSources -> {
                            eventsData.preferences_notifications_sources.clear();
                            eventsData.preferences_notifications_sources.addAll(selectedSources);
                            eventsData.savePreferences();
                            setSummaryForEventSources(R.string.pref_Notifications_EventSources_key, R.string.pref_Notifications_EventSources_description);
                        });
            } else if (eventConsumer.equals(getString(R.string.pref_Notifications2_EventSources_key))) {
                eventsData.selectEventSources(eventSources, new ArrayList<>(eventsData.preferences_notifications2_sources),
                        this, selectedSources -> {
                            eventsData.preferences_notifications2_sources.clear();
                            eventsData.preferences_notifications2_sources.addAll(selectedSources);
                            eventsData.savePreferences();
                            setSummaryForEventSources(R.string.pref_Notifications2_EventSources_key, R.string.pref_Notifications_EventSources_description);
                        });
            } else if (eventConsumer.equals(getString(R.string.pref_Quiz_EventSources_key))) {
                eventsData.selectEventSources(eventSources, new ArrayList<>(eventsData.preferences_quiz_sources),
                        this, selectedSources -> {
                            eventsData.preferences_quiz_sources.clear();
                            eventsData.preferences_quiz_sources.addAll(selectedSources);
                            eventsData.savePreferences();
                            setSummaryForEventSources(R.string.pref_Quiz_EventSources_key, R.string.pref_Quiz_EventSources_summary);
                        });
            }

        } catch (final Exception e) {
            Log.e(TAG, e.getMessage(), e);
            ToastExpander.showDebugMsg(this, StringUtils.getMethodName(3) + ": " + e);
        }
    }

    public void selectFactsCount(int queueNumber) {
        try {

        List<String> list = new ArrayList<>(Arrays.asList(getResources().getStringArray(R.array.pref_Notifications_FactEvents_Count_values)));
        ArrayAdapter<String> adapter = new SingleChoiceListAdapter(this, list, ta);

            AlertDialog.Builder builder = new AlertDialog.Builder(new ContextThemeWrapper(this, ContactsEvents.getInstance().preferences_theme.themeDialog))
                    .setTitle(R.string.pref_Notifications_FactEvents_Count_title)
                    .setIcon(android.R.drawable.ic_menu_day)
                    .setAdapter(adapter, null)
                    .setNegativeButton(R.string.button_cancel, (dialog, which) -> dialog.cancel())
                    .setCancelable(true);

            AlertDialog alertToShow = builder.create();

            ListView listView = alertToShow.getListView();
            listView.setItemsCanFocus(false);
            listView.setChoiceMode(ListView.CHOICE_MODE_SINGLE);
            listView.setPadding(
                    (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 32, ta.getResources().getDisplayMetrics()),
                    0,
                    (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 16, ta.getResources().getDisplayMetrics()),
                    0
            );
            listView.setOnItemClickListener((parent, view, position, id) -> {
                if (queueNumber == 2) {
                    eventsData.preferences_notifications2_fact_event_count = Integer.parseInt(list.get(position));
                } else {
                    eventsData.preferences_notifications_fact_event_count = Integer.parseInt(list.get(position));
                }
                eventsData.savePreferences();
                alertToShow.dismiss();
            });

            alertToShow.setOnShowListener(arg0 -> {
                alertToShow.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(ta.getColor(R.styleable.Theme_dialogButtonColor, 0));
                int fact_event_count;
                if (queueNumber == 2) {
                    fact_event_count = eventsData.preferences_notifications2_fact_event_count;
                } else {
                    fact_event_count = eventsData.preferences_notifications_fact_event_count;
                }
                listView.setItemChecked(list.indexOf(Integer.toString(fact_event_count)), true);
            });

            alertToShow.requestWindowFeature(Window.FEATURE_NO_TITLE);
            alertToShow.show();


        } catch (final Exception e) {
            Log.e(TAG, e.getMessage(), e);
            ToastExpander.showDebugMsg(this, StringUtils.getMethodName(3) + ": " + e);
        }
    }

    public void syncCalendars() {
        try {

            if (DeviceTools.checkNoCalendarAccess(this)) return;

            String authority = CalendarContract.Calendars.CONTENT_URI.getAuthority();
            AccountManager accountManager = AccountManager.get(getApplicationContext());

            Account[] accounts = accountManager.getAccountsByType(null);
            for (Account account : accounts) {
                Bundle extras = new Bundle();
                extras.putBoolean(ContentResolver.SYNC_EXTRAS_MANUAL, true);
                ToastExpander.showMsg(this, getString(R.string.pref_Help_CalendarSync_result, account.type));
                ContentResolver.requestSync(account, authority, extras);
            }

        } catch (Exception e) {
            Log.e(TAG, e.getMessage(), e);
            ToastExpander.showDebugMsg(this, StringUtils.getMethodName(3) + ": " + e);
        }
    }

    void requestContactsPermission(int resultCode) {
        requestPermissionsIfNeeded(new String[]{
                Manifest.permission.READ_CONTACTS,
                Manifest.permission.GET_ACCOUNTS
        }, resultCode);
    }

    void requestCalendarPermission(int resultCode) {
        requestPermissionsIfNeeded(new String[]{
                Manifest.permission.READ_CALENDAR
        }, resultCode);
    }

    private void requestPermissionsIfNeeded(@NonNull String[] permissions, int requestCode) {
        try {
            List<String> neededPermissions = new ArrayList<>();

            for (String permission : permissions) {
                if (ContextCompat.checkSelfPermission(this, permission) != PackageManager.PERMISSION_GRANTED) {
                    neededPermissions.add(permission);
                }
            }

            if (neededPermissions.isEmpty()) {
                handlePermissionGranted(requestCode);
                return;
            }

            ActivityCompat.requestPermissions(
                    this,
                    neededPermissions.toArray(new String[0]),
                    requestCode
            );
        } catch (Exception e) {
            Log.e(TAG, e.getMessage(), e);
            ToastExpander.showDebugMsg(this, StringUtils.getMethodName(3) + ": " + e);
        }
    }

    private void openApplicationDetailsSettings() {
        try {
            startActivity(new Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse(Constants.URI_PACKAGE + getPackageName())
            ));
        } catch (ActivityNotFoundException e) {
            try {
                startActivity(new Intent(Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS));
            } catch (ActivityNotFoundException ignored) {
            }
        }
    }

    private void handlePermissionGranted(int requestCode) {
        if (requestCode == Constants.MY_PERMISSIONS_REQUEST_GET_ACCOUNTS
                || requestCode == Constants.MY_PERMISSIONS_REQUEST_READ_CONTACTS) {
            selectAccounts();
        } else if (requestCode == Constants.MY_PERMISSIONS_REQUEST_READ_CALENDAR) {
            if (this.eventTypeForSelect != null && !this.eventTypeForSelect.isEmpty()) {
                selectCalendars(this.eventTypeForSelect);
            }
        } else if (requestCode == Constants.MY_PERMISSIONS_REQUEST_READ_CALENDAR_2
                || requestCode == Constants.MY_PERMISSIONS_REQUEST_READ_CONTACTS_2) {
            updateVisibility();
        } else if (requestCode == Constants.MY_PERMISSIONS_REQUEST_POST_NOTIFICATIONS) {
            if (eventsData != null) {
                eventsData.initNotifications();
            }
        }
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, Intent resultData) {

        try {

            if (resultCode == Activity.RESULT_OK && resultData != null) {

                if (requestCode == Constants.RESULT_PICK_FILE) {
                    Uri uri = resultData.getData();
                    if (uri != null) {
                        new Thread(() -> {
                            //todo: сделать так во всех вызовах readFileToString
                            final String fileContent = StringUtils.readFileToString(uri.toString(), null, eventsData.getContext(), eventsData.getResources());
                            runOnUiThread(() -> {
                                if (!fileContent.isEmpty()) {
                                    String filename = DeviceTools.getPath(this, uri);
                                    if (!filename.isEmpty()) {
                                        try {
                                            this.grantUriPermission(this.getPackageName(), uri, Intent.FLAG_GRANT_READ_URI_PERMISSION | android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION | android.content.Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
                                            this.getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION | android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
                                            filesList.add(filename.concat("|").concat(uri.toString()));
                                            selectFiles(this.eventTypeForSelect);
                                        } catch (Exception e) {
                                            ToastExpander.showDebugMsg(this, getString(R.string.msg_file_access_read_error, uri.getPath()));
                                        }
                                    }
                                } else {
                                    ToastExpander.showInfoMsg(this, getString(R.string.msg_file_open_error) + uri.getPath());
                                }
                            });
                        }).start();
                    }

                } else if (requestCode == Constants.RESULT_PICK_RINGTONE) {

                    // Выбрана системная мелодия (через RingtoneManager)
                    Uri pickedUri = resultData.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI);
                    if (pickedUri == null) {
                       pickedUri = Settings.System.DEFAULT_NOTIFICATION_URI;
                    } else {
                        // Убираем query-параметры для стабильного сравнения
                        pickedUri = pickedUri.buildUpon().clearQuery().build();
                    }

                    // Сохраняем новый URI
                    Uri oldUri;
                    if (runningQueue == 1) {
                        oldUri = TextUtils.isEmpty(eventsData.preferences_notifications_ringtone) ? null : Uri.parse(eventsData.preferences_notifications_ringtone);
                        eventsData.preferences_notifications_ringtone = (pickedUri != null) ? pickedUri.toString() : "";
                    } else {
                        oldUri = TextUtils.isEmpty(eventsData.preferences_notifications2_ringtone) ? null : Uri.parse(eventsData.preferences_notifications2_ringtone);
                        eventsData.preferences_notifications2_ringtone = (pickedUri != null) ? pickedUri.toString() : "";
                    }
                    eventsData.savePreferences();

                    // Удаляем неиспользуемый файл
                    removeUselessMelody(oldUri);

                    runningQueue = 0;
                    setSummaryForNotificationsRingtone();

                } else if (requestCode == Constants.RESULT_PICK_CUSTOM_RINGTONE) {

                    Uri sourceUri = resultData.getData();
                    if (sourceUri == null) return;

                    String displayName = getDisplayNameFromUri(sourceUri);
                    String safeName = sanitizeFileName(displayName);
                    if (!safeName.contains(".")) safeName += ".mp3";
                    Uri newUri;

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {

                        // MediaStore
                        ContentValues values = new ContentValues();
                        values.put(MediaStore.Audio.Media.DISPLAY_NAME, safeName);
                        values.put(MediaStore.Audio.Media.MIME_TYPE, "audio/mpeg");
                        values.put(MediaStore.Audio.Media.RELATIVE_PATH, android.os.Environment.DIRECTORY_NOTIFICATIONS);
                        values.put(MediaStore.Audio.Media.IS_NOTIFICATION, 1);
                        values.put(MediaStore.Audio.Media.IS_RINGTONE, 0);
                        values.put(MediaStore.Audio.Media.IS_ALARM, 0);
                        values.put(MediaStore.Audio.Media.IS_MUSIC, 0);

                        newUri = getContentResolver().insert(
                                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values);
                        if (newUri != null) {
                            try (InputStream in = getContentResolver().openInputStream(sourceUri);
                                 OutputStream out = getContentResolver().openOutputStream(newUri)) {
                                if (in == null || out == null) {
                                    Log.e(TAG, "Failed to open streams for MediaStore copy");
                                    newUri = null; // Сбрасываем, чтобы не сохранить битую ссылку
                                } else {
                                    byte[] buf = new byte[8192];
                                    int n;
                                    while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                                }
                            } catch (IOException e) {
                                Log.e(TAG, "Error copying to MediaStore", e);
                                newUri = null; // Сбрасываем при ошибке
                            }
                        }

                    } else {

                        //Копируем файл в папку приложения
                        File targetFile = new File(getFilesDir(), safeName);
                        try (InputStream in = getContentResolver().openInputStream(sourceUri);
                             OutputStream out = new FileOutputStream(targetFile)) {
                            if (in == null) {
                                ToastExpander.showInfoMsg(this, getString(R.string.msg_file_open_error) + sourceUri);
                                return;
                            }
                            byte[] buf = new byte[8192];
                            int n;
                            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                        } catch (IOException e) {
                            ToastExpander.showDebugMsg(this, getString(R.string.msg_ringtone_copy_error));
                            return;
                        }

                        // Сохраняем путь до новой мелодии в настройку
                        newUri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", targetFile);
                    }

                    if (newUri == null) {
                        newUri = Settings.System.DEFAULT_NOTIFICATION_URI;
                        ToastExpander.showInfoMsg(this, getString(R.string.msg_ringtone_copy_error));
                    }

                    Uri oldUri;
                    if (runningQueue == 1) {
                        oldUri = TextUtils.isEmpty(eventsData.preferences_notifications_ringtone) ? null : Uri.parse(eventsData.preferences_notifications_ringtone);
                        eventsData.preferences_notifications_ringtone = newUri.toString();
                    } else {
                        oldUri = TextUtils.isEmpty(eventsData.preferences_notifications2_ringtone) ? null : Uri.parse(eventsData.preferences_notifications2_ringtone);
                        eventsData.preferences_notifications2_ringtone = newUri.toString();
                    }
                    eventsData.savePreferences();

                    // Удаляем неиспользуемый файл
                    removeUselessMelody(oldUri);

                    runningQueue = 0;
                    setSummaryForNotificationsRingtone();

                } else if (requestCode == Constants.RESULT_PICK_FILE_FOR_EXPORT_PREFERENCES) {
                    Uri uri = resultData.getData();
                    if (uri != null) {
                        exportPreferences(uri);
                    }

                } else if (requestCode == Constants.RESULT_PICK_FILE_FOR_IMPORT_PREFERENCES) {
                    Uri uri = resultData.getData();
                    if (uri != null) {
                        importPreferences(ImportStage.doClean, uri);
                    }

                } else if (requestCode == Constants.RESULT_PICK_FILE_FOR_BACKUP_LOCAL_EVENTS) {
                    Uri uri = resultData.getData();
                    if (uri != null) {
                        exportLocalEvents(uri);
                    }

                } else if (requestCode == Constants.RESULT_PICK_FILE_FOR_RESTORE_LOCAL_EVENTS) {
                    Uri uri = resultData.getData();
                    if (uri != null) {
                        importLocalEvents(ImportStage.doClean, uri);
                    }

                } else if (requestCode == Constants.RESULT_PICK_FILE_FOR_IMPORT_EVENTS) {
                    Uri uri = resultData.getData();
                    if (uri != null) {
                        Intent intent = new Intent(this, EventImporterActivity.class);
                        intent.setAction(Constants.ACTION_IMPORT_EVENTS);
                        intent.putExtra(Constants.EXTRA_URL, uri.toString());
                        try {
                            startActivityForResult(intent, Constants.RESULT_IMPORT_EVENTS);
                        } catch (ActivityNotFoundException e) { /**/ }
                    }

                } else if (requestCode == Constants.RESULT_PICK_ICON_FILE) {
                    Uri sourceUri = resultData.getData();
                    if (sourceUri == null || eventTypeForIconPick == null) return;

                    // 1. Удаляем старый file-icon для этого типа (если был)
                    removeOldIconFile(eventTypeForIconPick);

                    // 2. Копируем файл в приватную папку приложения
                    File destDir = new File(getFilesDir(), "event_icons");
                    if (!destDir.exists() && !destDir.mkdirs()) {
                        Log.w(TAG, "Failed to create folder: " + destDir);
                        return;
                    }

                    String ext = getFileExtensionFromUri(sourceUri);
                    if (ext.isEmpty()) ext = "png";
                    String fileName = eventTypeForIconPick + "_" + System.currentTimeMillis() + "." + ext;
                    File destFile = new File(destDir, fileName);

                    try (InputStream in = getContentResolver().openInputStream(sourceUri);
                         OutputStream out = new FileOutputStream(destFile)) {
                        if (in == null) {
                            ToastExpander.showInfoMsg(this, getString(R.string.msg_file_open_error) + sourceUri);
                            return;
                        }
                        byte[] buf = new byte[8192];
                        int n;
                        while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                    } catch (IOException e) {
                        ToastExpander.showDebugMsg(this, getString(R.string.msg_icon_copy_error));
                        if (destFile.exists() && !destFile.delete()) {
                            Log.w(TAG, "Failed to delete old icon: " + destFile);
                        }
                        return;
                    }

                    // 3. Сохраняем путь с префиксом "file:"
                    eventsData.setEventIcon(eventTypeForIconPick, Constants.ICON_PREFIX_FILE + destFile.getAbsolutePath());
                    eventsData.savePreferences();

                    ToastExpander.showInfoMsg(this, getString(R.string.msg_event_icon_changed));
                    setupEventTypeActions();
                    eventsData.needUpdateEventList = true;
                    eventTypeForIconPick = null;
                }

            } else {

                super.onActivityResult(requestCode, resultCode, resultData);

            }

        } catch (Exception e) {
            Log.e(TAG, e.getMessage(), e);
            ToastExpander.showDebugMsg(this, StringUtils.getMethodName(3) + ": " + e);
        }
    }

    private void removeOldIconFile(@NonNull String eventType) {
        String oldValue = eventsData.preferences_event_icons.get(eventType);
        if (oldValue != null && oldValue.startsWith(Constants.ICON_PREFIX_FILE)) {
            File oldFile = new File(oldValue.substring(Constants.ICON_PREFIX_FILE.length()));
            if (oldFile.exists() && !oldFile.delete()) {
                Log.w(TAG, "Failed to delete old icon file: " + oldFile);
            }
        }
    }

    @NonNull
    private String getFileExtensionFromUri(@NonNull Uri uri) {
        String name = null;
        try (Cursor cursor = getContentResolver().query(uri, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (idx >= 0) name = cursor.getString(idx);
            }
        } catch (Exception ignored) {}
        if (name == null) name = uri.getLastPathSegment();
        if (name == null) return "";
        int dot = name.lastIndexOf('.');
        return dot > 0 ? name.substring(dot + 1).toLowerCase() : "";
    }

    /** Удаление неиспользуемой мелодии
     * @param oldUri Uri мелодии
     */
    private void removeUselessMelody(Uri oldUri) {
        try {

            if (oldUri == null) return;

            // 1. Проверяем, не используется ли этот файл сейчас в одной из очередей
            boolean isUsed = false;
            Uri savedUri1 = TextUtils.isEmpty(eventsData.preferences_notifications_ringtone) ? null : Uri.parse(eventsData.preferences_notifications_ringtone);
            if (oldUri.equals(savedUri1)) isUsed = true;

            Uri savedUri2 = TextUtils.isEmpty(eventsData.preferences_notifications2_ringtone) ? null : Uri.parse(eventsData.preferences_notifications2_ringtone);
            if (oldUri.equals(savedUri2)) isUsed = true;

            if (isUsed) return; // Не удаляем, если мелодия всё ещё назначена

            // 2. Если это старый FileProvider URI -> удаляем физический файл из getFilesDir()
            if (isFileProviderUri(oldUri)) {
                String oldName = getFileNameFromFileProviderUri(oldUri);
                if (oldName != null) {
                    File oldFile = new File(getFilesDir(), oldName);
                    if (oldFile.exists() && !oldFile.delete()) {
                        Log.w(TAG, "Failed to delete old ringtone file: " + oldFile);
                    }
                }
            }
            // 3. Если это MediaStore URI (Android 10+) -> удаляем через ContentResolver
            else if ("content".equals(oldUri.getScheme()) && oldUri.getAuthority() != null && oldUri.getAuthority().contains("media")) {
                try {
                    int deletedRows = getContentResolver().delete(oldUri, null, null);
                    if (deletedRows == 0) {
                        Log.w(TAG, "Failed to delete MediaStore ringtone: " + oldUri);
                    }
                } catch (Exception e) {
                    Log.e(TAG, "Error deleting MediaStore ringtone", e);
                }
            }

        } catch (Exception e) {
            Log.e(TAG, e.getMessage(), e);
            ToastExpander.showDebugMsg(this, StringUtils.getMethodName(3) + ": " + e);
        }
    }

    public static List<Integer> getResourceColorList(Context context, @ArrayRes int arrayResId) {
        try (TypedArray ta = context.getResources().obtainTypedArray(arrayResId)) {
            List<Integer> colors = new ArrayList<>();
            for (int i = 0; i < ta.length(); i++) {
                int color = ContextCompat.getColor(context, ta.getResourceId(i, android.R.color.black));
                colors.add(color);
            }
            return colors;
        }
    }

    public static List<Integer> getResourceList(Context context, @ArrayRes int arrayResId) {
        try (TypedArray ta = context.getResources().obtainTypedArray(arrayResId)) {
            List<Integer> res = new ArrayList<>();
            for (int i = 0; i < ta.length(); i++) {
                res.add(ta.getResourceId(i, 0));
            }
            return res;
        }
    }

    /** Возвращает наименования встроенных справочников по hash
     * @param preferences Список hash справочников
     * @param packPrefix Префикс массива событий в ресурсах
     * @param eventIdHashPrefix Префикс ID для hash
     */
    @SuppressLint("DiscouragedApi")
    @NonNull private List<String> getEmbeddedPacksTitles(@NonNull Set<String> preferences, @NonNull String packPrefix, @NonNull String eventIdHashPrefix) {
        final List<String> eventSourcesTitles = new ArrayList<>();
        try {


            int eventsPackCount = 1;
            int packId = getResources().getIdentifier(packPrefix + eventsPackCount, Constants.RES_TYPE_STRING_ARRAY, getPackageName());
            while (packId > 0) {
                try {
                    String[] eventsPack = getResources().getStringArray(packId);
                    String packHash = StringUtils.getHash(eventIdHashPrefix + eventsPack[0]);

                    if (preferences.contains(packHash)) {
                        eventSourcesTitles.add(eventsPack[0]);
                    }

                } catch (Resources.NotFoundException ignored) { /**/ }

                eventsPackCount++;
                packId = getResources().getIdentifier(packPrefix + eventsPackCount, Constants.RES_TYPE_STRING_ARRAY, getPackageName());
            }

        } catch (Exception e) {
            Log.e(TAG, e.getMessage(), e);
            ToastExpander.showDebugMsg(this, StringUtils.getMethodName(3) + ": " + e);
        }
        return eventSourcesTitles;
    }

    /**
     Показывает диалог выбора доп. функций
     @param onConfirmed коллбэк, который выполнится при нажатии "ОК"
     */
    void selectEnabledFeatures(@Nullable Runnable onConfirmed) {
        try {
            TypedArray ta = getTheme().obtainStyledAttributes(R.styleable.Theme);
            List<String> featTitles = new ArrayList<>();
            List<String> featDescriptions = new ArrayList<>();
            List<String> featIds = new ArrayList<>();
            List<Integer> featIcons = new ArrayList<>();
            List<String> featIconsPackages = new ArrayList<>();
            String packageName = this.getPackageName();
            final int totalFeatures = ContactsEvents.EnabledFeatures.values().length;
            for (ContactsEvents.EnabledFeatures feature: ContactsEvents.EnabledFeatures.values()) {
                featTitles.add(feature.getName(this));
                featDescriptions.add(feature.getDescription(this));
                featIds.add(feature.getCode());
                featIcons.add(feature.getIcon());
                featIconsPackages.add(packageName);
            }
            ListAdapter adapter = new ContactsEvents.MultiCheckboxesAdapter(this, featTitles,
                    featDescriptions, featIcons, featIconsPackages, null, ta);
            final String baseTitle = getString(R.string.pref_EnabledFeatures_title);
            AlertDialog.Builder builder = new AlertDialog.Builder(new ContextThemeWrapper(this, eventsData.preferences_theme.themeDialog))
                    .setTitle(baseTitle)
                    .setIcon(android.R.drawable.ic_menu_manage)
                    .setAdapter(adapter, null)
                    .setPositiveButton(R.string.button_ok, (dialog, which) -> {
                        Set<String> featIdsSelected = new HashSet<>();
                        SparseBooleanArray checked = ((AlertDialog) dialog).getListView().getCheckedItemPositions();
                        for (int i = 0; i < checked.size(); i++) {
                            if (checked.get(checked.keyAt(i))) {
                                featIdsSelected.add(featIds.get(checked.keyAt(i)));
                            }
                        }
                        eventsData.setEnabledFeatures(featIdsSelected);
                        eventsData.savePreferences();
                        // Вызываем коллбэк, если передан
                        if (onConfirmed != null) {
                            onConfirmed.run();
                        }
                    })
                    .setNegativeButton(R.string.button_cancel, (dialog, which) -> dialog.cancel())
                    .setNeutralButton(R.string.msg_all, null)
                    .setCancelable(true);
            AlertDialog alertToShow = builder.create();
            ListView listView = alertToShow.getListView();
            listView.setItemsCanFocus(false);
            listView.setChoiceMode(ListView.CHOICE_MODE_MULTIPLE);

            // Лямбда для обновления заголовка со счётчиком
            final Runnable updateTitle = () -> alertToShow.setTitle(baseTitle + " (" + listView.getCheckedItemCount() + "/" + totalFeatures + ")");

            listView.setOnItemClickListener((parent, view, position, id) -> updateTitle.run());

            // Создаем InsetDrawable с отступами по бокам (5% с каждой стороны = 90% ширина)
            int dividerHeight = (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 1, getResources().getDisplayMetrics());
            int insetWidth = (int) (getResources().getDisplayMetrics().widthPixels * 0.05); // 5% с каждой стороны
            Drawable divider = new InsetDrawable(
                    new ColorDrawable(ta.getColor(R.styleable.Theme_listDividerColor, 0)),
                    insetWidth, 0, insetWidth, 0);
            listView.setDivider(divider);
            listView.setDividerHeight(dividerHeight);
            alertToShow.setOnShowListener(arg0 -> {
                //Только здесь работает
                int i = 0;
                for (ContactsEvents.EnabledFeatures feature: ContactsEvents.EnabledFeatures.values()) {
                    if (eventsData.isFeatureEnabled(feature.getCode())) {
                        listView.setItemChecked(i, true);
                    }
                    i++;
                }
                updateTitle.run();

                alertToShow.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v -> listView.post(() -> {
                    if (listView.getCheckedItemCount() < listView.getCount()) {
                        for (int item = 0; item < listView.getCount(); item++) {
                            listView.setItemChecked(item, true);
                        }
                    } else {
                        listView.clearChoices();
                    }
                    listView.invalidateViews();
                    updateTitle.run();
                }));
            });
            alertToShow.setOnDismissListener(dialog -> ta.recycle());
            alertToShow.requestWindowFeature(Window.FEATURE_NO_TITLE);
            alertToShow.show();
        } catch (final Exception e) {
            Log.e(TAG, e.getMessage(), e);
            ToastExpander.showDebugMsg(this, StringUtils.getMethodName(3) + ": " + e);
        }
    }

    private void setupEventTypeActions() {
        try {
            // Проверяем, включена ли функция "Больше настроек"
            boolean moreSettingsEnabled = eventsData.isFeatureEnabled(Constants.FEATURE_MORE_SETTINGS);

            // Маппинг: key Actions Preference -> тип события
            Map<String, String> actionsToEventType = new HashMap<>();
            actionsToEventType.put(getString(R.string.pref_CustomEvents_Birthday_Actions_key), Constants.EventType_BirthDay);
            actionsToEventType.put(getString(R.string.pref_CustomEvents_Anniversary_Actions_key), Constants.EventType_Anniversary);
            actionsToEventType.put(getString(R.string.pref_CustomEvents_NameDay_Actions_key), Constants.EventType_NameDay);
            actionsToEventType.put(getString(R.string.pref_CustomEvents_Crowning_Actions_key), Constants.EventType_Crowning);
            actionsToEventType.put(getString(R.string.pref_CustomEvents_Death_Actions_key), Constants.EventType_Death);
            actionsToEventType.put(getString(R.string.pref_CustomEvents_Another_Actions_key), Constants.EventType_Another);
            actionsToEventType.put(getString(R.string.pref_CustomEvents_Holiday_Actions_key), Constants.EventType_Holiday);
            actionsToEventType.put(getString(R.string.pref_CustomEvents_Other_Actions_key), Constants.EventType_Other);
            actionsToEventType.put(getString(R.string.pref_CustomEvents_Custom1_Actions_key), Constants.EventType_Custom1);
            actionsToEventType.put(getString(R.string.pref_CustomEvents_Custom2_Actions_key), Constants.EventType_Custom2);
            actionsToEventType.put(getString(R.string.pref_CustomEvents_Custom3_Actions_key), Constants.EventType_Custom3);
            actionsToEventType.put(getString(R.string.pref_CustomEvents_Custom4_Actions_key), Constants.EventType_Custom4);
            actionsToEventType.put(getString(R.string.pref_CustomEvents_Custom5_Actions_key), Constants.EventType_Custom5);
            actionsToEventType.put(getString(R.string.pref_CustomEvents_Fact_Actions_key), Constants.EventType_Fact);

            for (Map.Entry<String, String> entry : actionsToEventType.entrySet()) {
                Preference pref = findPreference(entry.getKey());
                if (pref instanceof EventTypeActionsPreference) {
                    EventTypeActionsPreference actionsPref = (EventTypeActionsPreference) pref;
                    String eventType = entry.getValue();
                    actionsPref.setEventType(eventType);
                    actionsPref.setCurrentEmoji(eventsData.getEventEmojiForType(eventType));
                    Drawable iconDrawable = eventsData.getEventIconDrawable(eventType);
                    actionsPref.setCurrentIconDrawable(iconDrawable);

                    // Управляем видимостью кнопок в зависимости от FEATURE_MORE_SETTINGS
                    actionsPref.setIconButtonVisible(moreSettingsEnabled);
                    actionsPref.setEmojiButtonVisible(moreSettingsEnabled);

                    // Кнопка заголовка видна только для пользовательских событий и фактов
                    boolean showTitleButton = isCaptionEditEnable(eventType);
                    actionsPref.setTitleButtonVisible(showTitleButton);

                    actionsPref.setOnActionClickListener(new EventTypeActionsPreference.OnActionClickListener() {
                        @Override
                        public void onIconClick(String eventType) {
                            selectEventIcon(eventType);
                        }
                        @Override
                        public void onEmojiClick(String eventType) {
                            selectEventEmoji(eventType);
                        }
                        @Override
                        public void onTitleClick(String eventType) {
                            if (isCaptionEditEnable(eventType)) {
                                openCaptionEditor(eventType);
                            }
                        }
                    });
                    actionsPref.refresh();
                }
            }
        } catch (Exception e) {
            Log.e(TAG, e.getMessage(), e);
            ToastExpander.showDebugMsg(this, StringUtils.getMethodName(3) + ": " + e);
        }
    }

    /**
     * Проверяет, можно ли для этого типа события менять заголовок
     */
    private boolean isCaptionEditEnable(String eventType) {
        return Constants.EventType_Custom1.equals(eventType)
                || Constants.EventType_Custom2.equals(eventType)
                || Constants.EventType_Custom3.equals(eventType)
                || Constants.EventType_Custom4.equals(eventType)
                || Constants.EventType_Custom5.equals(eventType);
    }

    private void selectEventIcon(String eventType) {
        try {
            List<String> iconNames = new ArrayList<>();
            List<String> iconValues = new ArrayList<>(); // строки "res:..." вместо int
            List<Object> iconImages = new ArrayList<>(); // для превью в диалоге

            // Стандартные иконки — формируем значения с префиксом "res:"
            addIconOption(iconNames, iconValues, iconImages, R.string.event_type_birthday, R.drawable.ic_event_birthday);
            addIconOption(iconNames, iconValues, iconImages, R.string.event_type_anniversary, R.drawable.ic_event_wedding);
            addIconOption(iconNames, iconValues, iconImages, R.string.event_type_nameday, R.drawable.ic_event_nameday);
            addIconOption(iconNames, iconValues, iconImages, R.string.event_type_crowning, R.drawable.ic_event_crowning);
            addIconOption(iconNames, iconValues, iconImages, R.string.event_type_death, R.drawable.ic_event_death);
            addIconOption(iconNames, iconValues, iconImages, R.string.event_type_holiday, R.drawable.ic_event_holiday);
            addIconOption(iconNames, iconValues, iconImages, R.string.event_type_holiday, R.drawable.ic_event_holiday2);
            addIconOption(iconNames, iconValues, iconImages, R.string.event_type_other, R.drawable.ic_event_other);
            addIconOption(iconNames, iconValues, iconImages, R.string.event_type_fact, R.drawable.ic_event_fact);
            addIconOption(iconNames, iconValues, iconImages, R.string.event_type_custom, R.drawable.ic_event_custom1);
            addIconOption(iconNames, iconValues, iconImages, R.string.event_type_custom, R.drawable.ic_event_custom2);
            addIconOption(iconNames, iconValues, iconImages, R.string.event_type_custom, R.drawable.ic_event_custom3);
            addIconOption(iconNames, iconValues, iconImages, R.string.event_type_custom, R.drawable.ic_event_custom4);
            addIconOption(iconNames, iconValues, iconImages, R.string.event_type_custom, R.drawable.ic_event_custom5);

            //Выбрать из файла
            iconNames.add(getString(R.string.dialog_select_event_icon_from_file));
            iconValues.add(null); // маркер — обработаем отдельно

            String currentIcon = eventsData.getEventIconForType(eventType);
            if (currentIcon.startsWith(Constants.ICON_PREFIX_FILE)) {
                Bitmap fileIcon = eventsData.getEventIconBitmap(eventType, 256);
                if (fileIcon != null) {
                    iconImages.add(fileIcon);
                } else {
                    iconImages.add(android.R.drawable.ic_menu_gallery);
                }
            } else {
                iconImages.add(android.R.drawable.ic_menu_gallery);
            }

            ListAdapter adapter = new ImageSelectAdapter(this, iconNames, iconImages,
                    ImageSelectAdapter.Scale.SQUARED, ta);

            AlertDialog.Builder builder = new AlertDialog.Builder(
                    new ContextThemeWrapper(this, ContactsEvents.getInstance().preferences_theme.themeDialog))
                    .setTitle(R.string.dialog_title_select_event_icon)
                    .setAdapter(adapter, null)
                    .setNegativeButton(R.string.button_cancel, (dialog, which) -> dialog.cancel())
                    .setNeutralButton(R.string.button_reset, (dialog, which) -> {
                        eventsData.preferences_event_icons.remove(eventType);
                        eventsData.savePreferences();
                        setupEventTypeActions();
                        ToastExpander.showInfoMsg(this, getString(R.string.msg_event_icon_changed));
                    })
                    .setCancelable(true);

            AlertDialog alertToShow = builder.create();
            ListView listView = alertToShow.getListView();
            listView.setItemsCanFocus(false);
            listView.setChoiceMode(ListView.CHOICE_MODE_SINGLE);

            listView.setOnItemClickListener((parent, view, position, id) -> {
                String iconValue = iconValues.get(position);
                if (iconValue == null) {
                    // Выбран пункт "Выбрать файл"
                    alertToShow.dismiss();
                    eventTypeForIconPick = eventType;
                    pickIconFile();
                } else {
                    eventsData.setEventIcon(eventType, iconValue);
                    eventsData.savePreferences();
                    alertToShow.dismiss();
                    ToastExpander.showInfoMsg(this, getString(R.string.msg_event_icon_changed));
                    setupEventTypeActions();
                    eventsData.needUpdateEventList = true;
                }
            });

            alertToShow.setOnShowListener(arg0 -> {
                alertToShow.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(ta.getColor(R.styleable.Theme_dialogButtonColor, 0));
                alertToShow.getButton(AlertDialog.BUTTON_NEUTRAL).setTextColor(ta.getColor(R.styleable.Theme_dialogButtonColor, 0));
                // Отмечаем текущую иконку
                String currentIconForCheck = eventsData.getEventIconForType(eventType);
                int currentIndex;
                if (currentIconForCheck.startsWith(Constants.ICON_PREFIX_FILE)) {
                    //Если выбрана иконка из файла — отмечаем последний пункт
                    currentIndex = iconValues.size() - 1;
                } else {
                    currentIndex = iconValues.indexOf(currentIconForCheck);
                }
                if (currentIndex >= 0) listView.setItemChecked(currentIndex, true);
            });
            alertToShow.requestWindowFeature(Window.FEATURE_NO_TITLE);
            alertToShow.show();
        } catch (Exception e) {
            Log.e(TAG, e.getMessage(), e);
            ToastExpander.showDebugMsg(this, StringUtils.getMethodName(3) + ": " + e);
        }
    }

    private void addIconOption(List<String> names, List<String> values, List<Object> images,
                               @StringRes int nameResId, @DrawableRes int drawableResId) {
        names.add(getString(nameResId));
        values.add(Constants.ICON_PREFIX_RES + getResources().getResourceEntryName(drawableResId));
        images.add(drawableResId);
    }

    private void pickIconFile() {
        try {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("image/*");
            intent.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{
                    Constants.MIME_IMAGE_JPEG, Constants.MIME_IMAGE_PNG, Constants.MIME_IMAGE_WEBP
            });
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            if (intent.resolveActivity(getPackageManager()) != null) {
                startActivityForResult(intent, Constants.RESULT_PICK_ICON_FILE);
            } else {
                ToastExpander.showInfoMsg(this, getString(R.string.msg_no_file_picker));
            }
        } catch (Exception e) {
            Log.e(TAG, e.getMessage(), e);
            ToastExpander.showDebugMsg(this, StringUtils.getMethodName(3) + ": " + e);
        }
    }

    /**
     * Открывает диалог выбора эмодзи для типа события.
     * Логика работы:
     * 1. Выбранный эмодзи хранится в переменной selectedEmoji на уровне метода (не в адаптере),
     *    чтобы сохранять состояние между сменами категорий.
     * 2. При смене категории адаптер грида пересоздаётся с текущим selectedEmoji.
     * 3. При выборе эмодзи обновляется selectedEmoji и пересоздаётся адаптер для отображения рамки.
     * 4. Кнопка "Сбросить" не закрывает диалог, а устанавливает эмодзи по умолчанию.
     */
    private void selectEventEmoji(String eventType) {
        try {
            // === 1. Инициализация диалога и UI элементов ===
            View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_emoji_picker, null);
            GridView emojiGrid = dialogView.findViewById(R.id.emoji_grid);
            Spinner categorySpinner = dialogView.findViewById(R.id.emoji_category_spinner);
            TextView emojiPreview = dialogView.findViewById(R.id.emoji_preview);

            // === 2. Получаем текущий выбранный эмодзи для этого типа события ===
            final String[] selectedEmoji = {eventsData.getEventEmojiForType(eventType).trim()};
            emojiPreview.setText(selectedEmoji[0]);

            // === 3. Инициализация Spinner категорий ===
            final List<String> allCategories = EmojiData.getAllCategories();
            EmojiCategoryAdapter categoryAdapter = new EmojiCategoryAdapter(this, allCategories);
            categorySpinner.setAdapter(categoryAdapter);

            // === 4. Инициализация GridView эмодзи ===
            final String[] selectedCategory = {allCategories.get(0)};
            List<String> initialEmojis = EmojiData.getEmojisForCategory(selectedCategory[0]);

            // Создаём адаптер грида, передавая текущий выбранный эмодзи для отображения рамки
            final EmojiPickerAdapter[] gridAdapterHolder = {new EmojiPickerAdapter(this, initialEmojis, selectedEmoji[0])};
            emojiGrid.setAdapter(gridAdapterHolder[0]);

            // === 5. Обработчик смены категории в Spinner ===
            categorySpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                @Override
                public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                    // Обновляем текущую категорию
                    selectedCategory[0] = allCategories.get(position);

                    // Получаем список эмодзи для новой категории
                    List<String> emojis = EmojiData.getEmojisForCategory(selectedCategory[0]);

                    // Пересоздаём адаптер грида с новым списком эмодзи и текущим выбранным эмодзи
                    // Это гарантирует, что рамка будет отображена, если выбранный эмодзи есть в новой категории
                    gridAdapterHolder[0] = new EmojiPickerAdapter(SettingsActivity.this, emojis, selectedEmoji[0]);
                    emojiGrid.setAdapter(gridAdapterHolder[0]);

                    // Если выбранный эмодзи есть в новой категории — скроллим к нему
                    int emojiIndex = emojis.indexOf(selectedEmoji[0]);
                    if (emojiIndex >= 0) {
                        emojiGrid.smoothScrollToPosition(emojiIndex);
                    }
                }

                @Override
                public void onNothingSelected(AdapterView<?> parent) {
                    // Ничего не делаем
                }
            });

            // === 6. Обработчик выбора эмодзи в сетке ===
            emojiGrid.setOnItemClickListener((parent, view, position, id) -> {
                String newSelectedEmoji = ((String) parent.getItemAtPosition(position)).trim();
                if (!newSelectedEmoji.isEmpty()) {
                    // Обновляем выбранный эмодзи
                    selectedEmoji[0] = newSelectedEmoji;
                    emojiPreview.setText(selectedEmoji[0]);

                    // Обновляем адаптер БЕЗ пересоздания — это сохраняет позицию скролла
                    gridAdapterHolder[0].updateSelectedEmoji(selectedEmoji[0]);

                    // Скроллим к выбранному эмодзи ТОЛЬКО если он не виден на экране
                    emojiGrid.post(() -> {
                        int firstVisible = emojiGrid.getFirstVisiblePosition();
                        int lastVisible = emojiGrid.getLastVisiblePosition();
                        if (position < firstVisible || position > lastVisible) {
                            emojiGrid.smoothScrollToPosition(position);
                        }
                    });
                }
            });

            // === 7. Создание AlertDialog ===
            AlertDialog.Builder builder = new AlertDialog.Builder(
                    new ContextThemeWrapper(this, ContactsEvents.getInstance().preferences_theme.themeDialog));
            builder.setTitle(R.string.dialog_title_select_event_emoji);
            builder.setView(dialogView);

            // Кнопка "ОК" — сохраняет выбранный эмодзи и закрывает диалог
            builder.setPositiveButton(R.string.button_ok, (dialog, which) -> {
                if (!selectedEmoji[0].isEmpty()) {
                    eventsData.setEventEmoji(eventType, selectedEmoji[0]);
                    eventsData.savePreferences();
                    setupEventTypeActions(); // Обновляем UI в настройках
                    ToastExpander.showInfoMsg(this,
                            getString(R.string.msg_event_emoji_changed, selectedEmoji[0]));
                    eventsData.needUpdateEventList = true; // Помечаем, что нужно обновить список событий
                }
            });

            // Кнопка "Отмена" — закрывает диалог без сохранения
            builder.setNegativeButton(R.string.button_cancel, (dialog, which) -> dialog.cancel());

            // Кнопка "Сбросить" — передаём null, чтобы диалог НЕ закрывался автоматически
            // Обработчик будет установлен позже в setOnShowListener
            builder.setNeutralButton(R.string.button_reset, null);

            // === 8. Настройка диалога после отображения ===
            AlertDialog alertToShow = builder.create();
            alertToShow.setOnShowListener(arg0 -> {
                // Устанавливаем цвета кнопок согласно теме
                alertToShow.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(
                        ta.getColor(R.styleable.Theme_dialogButtonColor, 0));
                alertToShow.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(
                        ta.getColor(R.styleable.Theme_dialogButtonColor, 0));
                alertToShow.getButton(AlertDialog.BUTTON_NEUTRAL).setTextColor(
                        ta.getColor(R.styleable.Theme_dialogButtonColor, 0));

                // === 8.1. Обработчик кнопки "Сбросить" ===
                // Переопределяем обработчик после show(), чтобы диалог не закрывался
                alertToShow.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v -> {
                    // Получаем эмодзи по умолчанию
                    String defaultEmoji = eventsData.getDefaultEmojiForType(eventType).trim();

                    // Удаляем кастомное значение из preferences
                    eventsData.preferences_event_emojis.remove(eventType);
                    eventsData.savePreferences();

                    // Обновляем UI
                    selectedEmoji[0] = defaultEmoji;
                    emojiPreview.setText(defaultEmoji);

                    // Находим категорию с дефолтным эмодзи
                    int categoryIndex = EmojiData.findCategoryIndexForEmoji(defaultEmoji);
                    selectedCategory[0] = allCategories.get(categoryIndex);

                    // Пересоздаём адаптер грида с дефолтным эмодзи
                    List<String> emojis = EmojiData.getEmojisForCategory(selectedCategory[0]);
                    gridAdapterHolder[0] = new EmojiPickerAdapter(SettingsActivity.this, emojis, selectedEmoji[0]);
                    emojiGrid.setAdapter(gridAdapterHolder[0]);

                    // Переключаем Spinner на нужную категорию
                    categorySpinner.setSelection(categoryIndex);

                    // Скроллим к дефолтному эмодзи
                    emojiGrid.post(() -> {
                        int emojiIndex = emojis.indexOf(defaultEmoji);
                        if (emojiIndex >= 0) {
                            int firstVisible = emojiGrid.getFirstVisiblePosition();
                            int lastVisible = emojiGrid.getLastVisiblePosition();
                            if (emojiIndex < firstVisible || emojiIndex > lastVisible) {
                                emojiGrid.smoothScrollToPosition(emojiIndex);
                            }
                        }
                    });

                    ToastExpander.showInfoMsg(this,
                            getString(R.string.msg_event_emoji_changed, defaultEmoji));
                });

                // === 8.2. При открытии диалога — находим категорию текущего эмодзи и скроллим к нему ===
                if (!selectedEmoji[0].isEmpty()) {
                    int categoryIndex = EmojiData.findCategoryIndexForEmoji(selectedEmoji[0]);
                    categorySpinner.setSelection(categoryIndex);

                    // После установки категории — скроллим к выбранному эмодзи
                    emojiGrid.post(() -> {
                        List<String> emojis = EmojiData.getEmojisForCategory(allCategories.get(categoryIndex));
                        int emojiIndex = emojis.indexOf(selectedEmoji[0]);
                        if (emojiIndex >= 0) {
                            int firstVisible = emojiGrid.getFirstVisiblePosition();
                            int lastVisible = emojiGrid.getLastVisiblePosition();
                            if (emojiIndex < firstVisible || emojiIndex > lastVisible) {
                                emojiGrid.smoothScrollToPosition(emojiIndex);
                            }
                        }
                    });
                }
            });

            alertToShow.requestWindowFeature(Window.FEATURE_NO_TITLE);
            alertToShow.show();
        } catch (Exception e) {
            Log.e(TAG, e.getMessage(), e);
            ToastExpander.showDebugMsg(this, StringUtils.getMethodName(3) + ": " + e);
        }
    }

    // Метод открытия редактора заголовка для пользовательских событий
    private void openCaptionEditor(String eventType) {
        try {
            String prefKey;
            String currentCaption;

            switch (eventType) {
                case Constants.EventType_Fact:
                    prefKey = getString(R.string.pref_CustomEvents_Fact_Caption_key);
                    currentCaption = eventsData.preferences_fact_caption;
                    break;
                case Constants.EventType_Custom1:
                    prefKey = getString(R.string.pref_CustomEvents_Custom1_Caption_key);
                    currentCaption = eventsData.preferences_customevent1_caption;
                    break;
                case Constants.EventType_Custom2:
                    prefKey = getString(R.string.pref_CustomEvents_Custom2_Caption_key);
                    currentCaption = eventsData.preferences_customevent2_caption;
                    break;
                case Constants.EventType_Custom3:
                    prefKey = getString(R.string.pref_CustomEvents_Custom3_Caption_key);
                    currentCaption = eventsData.preferences_customevent3_caption;
                    break;
                case Constants.EventType_Custom4:
                    prefKey = getString(R.string.pref_CustomEvents_Custom4_Caption_key);
                    currentCaption = eventsData.preferences_customevent4_caption;
                    break;
                case Constants.EventType_Custom5:
                    prefKey = getString(R.string.pref_CustomEvents_Custom5_Caption_key);
                    currentCaption = eventsData.preferences_customevent5_caption;
                    break;
                default:
                    return;
            }

            // Создаём диалог редактирования заголовка
            int themeEditText = ContactsEvents.getInstance().preferences_theme.themeEditText != 0
                    ? ContactsEvents.getInstance().preferences_theme.themeEditText
                    : ContactsEvents.themeEditText_default;

            AlertDialog.Builder builder = new AlertDialog.Builder(
                    new ContextThemeWrapper(this, themeEditText));
            builder.setTitle(R.string.pref_CustomEvents_Custom_Caption_title);
            builder.setIcon(android.R.drawable.ic_menu_edit);

            final EditText input = new EditText(this);
            input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
            // Устанавливаем текст только если он не пустой
            if (!currentCaption.isEmpty()) {
                input.setText(currentCaption);
            }
            input.setHint(R.string.pref_CustomEvent_Caption_hint);
            input.setTextSize(16);
            input.setSingleLine(true);
            builder.setView(input);

            builder.setPositiveButton(R.string.button_ok, (dialog, which) -> {/**/});
            builder.setNegativeButton(R.string.button_cancel, (dialog1, which) -> dialog1.cancel());

            AlertDialog alertToShow = builder.create();
            alertToShow.setOnShowListener(arg0 -> {
                alertToShow.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(
                        ta.getColor(R.styleable.Theme_dialogButtonColor, 0));
                alertToShow.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(
                        ta.getColor(R.styleable.Theme_dialogButtonColor, 0));
            });
            alertToShow.requestWindowFeature(Window.FEATURE_NO_TITLE);
            input.requestFocus();
            if (alertToShow.getWindow() != null)
                alertToShow.getWindow().setSoftInputMode(
                        WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
            alertToShow.show();

            if (alertToShow.getWindow() != null) {
                alertToShow.getWindow().setBackgroundDrawable(
                        new ColorDrawable(ta.getColor(R.styleable.Theme_editTextBackgroundCustom, 0)));
            }

            // Обработчик кнопки OK
            alertToShow.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
                String newCaption = input.getText().toString().trim();
                // Сохраняем новый заголовок (даже если пустой)
                SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(this);
                preferences.edit().putString(prefKey, newCaption).apply();
                // Обновляем данные
                eventsData.getPreferences();
                updateTitles(); // Обновляем заголовки категорий в настройках
                setupEventTypeActions(); // Обновляем превью эмодзи
                if (!newCaption.isEmpty()) {
                    ToastExpander.showInfoMsg(this,
                            getString(R.string.msg_event_type_label_set, newCaption));
                }
                alertToShow.dismiss();
            });

        } catch (Exception e) {
            Log.e(TAG, e.getMessage(), e);
            ToastExpander.showDebugMsg(this, StringUtils.getMethodName(3) + ": " + e);
        }
    }

    //https://stackoverflow.com/questions/10932832/multiple-choice-alertdialog-with-custom-adapter
    //https://stackoverflow.com/questions/8533394/icons-in-a-list-dialog
    //https://stackoverflow.com/questions/16932895/how-to-override-the-style-of-android-r-layout-simple-list-item-multiple-choice
    //https://stackoverflow.com/questions/7021578/resize-drawable-in-android/23570811
    //https://stackoverflow.com/questions/50077917/android-graphics-drawable-adaptiveicondrawable-cannot-be-cast-to-android-graphic
    private static class AccountsListAdapter extends ArrayAdapter<String> {

        private static final String TAG = "AccountsListAdapter";
        private final List<Integer> images;
        private final List<String> packages;
        private final TypedArray ta;
        private final PackageManager pm = getContext().getPackageManager();

        AccountsListAdapter(Context context, List<String> items, List<Integer> images, List<String> packages, TypedArray theme) {
            super(context, R.layout.settings_list_item_multiple_choice, items); //simple_list_item_multiple_choice
            this.images = images;
            this.packages = packages;
            this.ta = theme;
        }

        @NonNull
        @Override
        public View getView(int position, View convertView, @NonNull ViewGroup parent) {
            View view = super.getView(position, convertView, parent);

            try {

                CheckedTextView textView = view.findViewById(android.R.id.text1);

                if (ta != null) textView.setTextColor(ta.getColor(R.styleable.Theme_dialogTextColor, 0));
                textView.setTextSize(16);
                textView.setMaxLines(5);

                if (images != null) {
                    Drawable icon = pm.getDrawable(packages.get(position), images.get(position), null);
                    if (icon != null) {
                        Bitmap bmp = Bitmap.createBitmap(icon.getIntrinsicWidth(), icon.getIntrinsicHeight(), Bitmap.Config.ARGB_8888);
                        Canvas canvas = new Canvas(bmp);
                        icon.setBounds(0, 0, canvas.getWidth(), canvas.getHeight());
                        icon.draw(canvas);
                        Bitmap bitmapResized = Bitmap.createScaledBitmap(bmp, 100, 100, false);
                        bmp.recycle();
                        textView.setCompoundDrawablesRelativeWithIntrinsicBounds(new BitmapDrawable(getContext().getResources(), bitmapResized), null, null, null);
                    }
                }
                textView.setCompoundDrawablePadding((int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 12, displayMetrics));

            } catch (Exception e) {
                Log.e(TAG, e.getMessage(), e);
                ToastExpander.showDebugMsg(getContext(), StringUtils.getMethodName(3) + ": " + e);
            }

            return view;
        }

    }

    private static class ThemeListAdapter extends ArrayAdapter<String> {

        private static final String TAG = "ImageSelectAdapter";
        private final List<Integer> colors;
        private final TypedArray ta;

        ThemeListAdapter(Context context, List<String> items, List<Integer> colors, TypedArray theme) {
            super(context, R.layout.settings_list_item_single_choice, items);
            this.colors = colors;
            this.ta = theme;
        }

        @NonNull
        @Override
        public View getView(int position, View convertView, @NonNull ViewGroup parent) {
            View view = super.getView(position, convertView, parent);

            try {

                CheckedTextView textView = view.findViewById(android.R.id.text1);

                if (ta != null) textView.setTextColor(ta.getColor(R.styleable.Theme_dialogTextColor, 0));
                textView.setTextSize(16);
                textView.setMaxLines(5);

                int colorCircle = colors.get(position);
                int borderColor;
                if ((Color.red(colorCircle) + Color.green(colorCircle) + Color.blue(colorCircle)) > 60) {
                    borderColor = Color.rgb(
                            Color.red(colorCircle) * 192 / 256,
                            Color.green(colorCircle) * 192 / 256,
                            Color.blue(colorCircle) * 192 / 256);
                } else {
                    borderColor = Color.rgb(
                            192,
                            192,
                            192);
                }

                GradientDrawable oval = new GradientDrawable();
                oval.setShape(GradientDrawable.OVAL);
                oval.setSize(80, 80);
                oval.setColor(colorCircle);
                oval.setStroke((int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 1, displayMetrics), borderColor);
                textView.setCompoundDrawablesRelativeWithIntrinsicBounds(oval, null, null, null);

                textView.setCompoundDrawablePadding((int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 12, displayMetrics));

            } catch (Exception e) {
                Log.e(TAG, e.getMessage(), e);
                ToastExpander.showDebugMsg(getContext(), StringUtils.getMethodName(3) + ": " + e);
            }

            return view;
        }

    }

    private static class SingleChoiceListAdapter extends ArrayAdapter<String> {

        private static final String TAG = "SingleChoiceListAdapter";
        private final TypedArray ta;

        SingleChoiceListAdapter(Context context, List<String> items, TypedArray theme) {
            super(context, R.layout.settings_list_item_single_choice, items);
            this.ta = theme;
        }

        @NonNull
        @Override
        public View getView(int position, View convertView, @NonNull ViewGroup parent) {
            View view = super.getView(position, convertView, parent);

            try {

                CheckedTextView textView = view.findViewById(android.R.id.text1);

                if (ta != null) textView.setTextColor(ta.getColor(R.styleable.Theme_dialogTextColor, 0));
                textView.setTextSize(16);
                textView.setMaxLines(5);

            } catch (Exception e) {
                Log.e(TAG, e.getMessage(), e);
                ToastExpander.showDebugMsg(getContext(), StringUtils.getMethodName(3) + ": " + e);
            }

            return view;
        }

    }

    private synchronized static void setDisplayMetrics(DisplayMetrics ds) {displayMetrics = ds;}

    /** Хелпер для безопасного получения строки из ресурса (String или Integer)
     * @param resId id ресурса
     * @return Значение
     */
    private String getResourceString(@AnyRes int resId) {
        if (resId == 0) {
            return null; // Или пустую строку, в зависимости от логики
        }
        try {
            // Пробуем как строку
            return getString(resId);
        } catch (Resources.NotFoundException e) {
            try {
                // Если не строка, пробуем как целое число
                return String.valueOf(getResources().getInteger(resId));
            } catch (Resources.NotFoundException e2) {
                // Если ни то, ни другое — логируем или возвращаем null
                return null;
            }
        }
    }

}