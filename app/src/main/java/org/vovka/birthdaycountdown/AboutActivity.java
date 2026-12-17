/*
 * *
 *  * Created by Vladimir Belov on 17.12.2026, 18:19
 *  * Copyright (c) 2018 - 2026. All rights reserved.
 *  * Last modified 17.12.2026, 13:59
 *
 */

package org.vovka.birthdaycountdown;

import android.Manifest;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.Resources;
import android.content.res.TypedArray;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.preference.PreferenceManager;
import android.text.method.LinkMovementMethod;
import android.util.DisplayMetrics;
import android.util.Log;
import android.view.View;
import android.view.Window;
import android.webkit.WebView;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.RelativeLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.content.res.AppCompatResources;
import androidx.appcompat.widget.Toolbar;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.text.HtmlCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import org.vovka.birthdaycountdown.utils.AppDateUtils;
import org.vovka.birthdaycountdown.utils.DeviceTools;
import org.vovka.birthdaycountdown.utils.ImageUtils;
import org.vovka.birthdaycountdown.utils.StringUtils;

import java.util.Date;
import java.util.Map;

//todo: подсветка нововведений в интерфейсе
// https://stackoverflow.com/questions/44826452/highlight-new-feature-in-android/44826950
// https://github.com/apuder/Highlight

/**
 * Класс AboutActivity отображает информацию о приложении, включая версию,
 * сведения о сборке, журнал изменений и статистику. Также он предоставляет ссылки
 * на адрес электронной почты приложения, страницы в магазинах приложений и другие
 * связанные ресурсы.
 * <p>
 */
public class AboutActivity extends AppCompatActivity {

    private static final String TAG = "AboutActivity";
    ContactsEvents eventsData;
    int counterClicks = 0;
    private Toast mToast = null;
    private String localeAtCreate = "";

    public void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);
        TypedArray ta = null;
        try {

            eventsData = ContactsEvents.getInstance();
            eventsData.initLanguage(this);
            localeAtCreate = eventsData.currentLocale;

            this.setTheme(eventsData.preferences_theme.themeMain);
            setContentView(R.layout.activity_changelog);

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

            View layoutMain = findViewById(R.id.layout_main);
            if (DeviceTools.isEdgeToEdge()) {
                View layoutCoordinator = findViewById(R.id.coordinator);
                ViewCompat.setOnApplyWindowInsetsListener(layoutCoordinator, (v, windowInsets) -> {
                    Insets statusBarInsets = windowInsets.getInsets(WindowInsetsCompat.Type.statusBars());
                    layoutCoordinator.setPadding(0, statusBarInsets.top, 0, statusBarInsets.bottom);
                    layoutMain.setPadding(0, statusBarInsets.bottom + ImageUtils.Sp2Px(getResources(), 62), 0, 0);

                    return WindowInsetsCompat.CONSUMED;
                });
            } else {
                layoutMain.setPadding(0, ImageUtils.Dip2Px(getResources(), 62), 0, 0);
            }

            //Отступы всего окна
            RelativeLayout.MarginLayoutParams marginParams = (RelativeLayout.MarginLayoutParams) layoutMain.getLayoutParams();
            marginParams.setMargins(
                    (int) (eventsData.preferences_list_margin * eventsData.displayMetrics_density + 0.5f),
                    ImageUtils.Dip2Px(getResources(), eventsData.preferences_list_top_padding),
                    (int) (eventsData.preferences_list_margin * eventsData.displayMetrics_density + 0.5f),
                    marginParams.bottomMargin);
            layoutMain.setLayoutParams(marginParams);

            Toolbar toolbar = findViewById(R.id.toolbar);
            toolbar.setPopupTheme(eventsData.preferences_theme.themePopup);

            //Цвет заголовка окна
            ta = this.getTheme().obtainStyledAttributes(R.styleable.Theme);
            toolbar.setTitleTextColor(ta.getColor(R.styleable.Theme_windowTitleTextColor, ContextCompat.getColor(this, R.color.white)));
            setSupportActionBar(toolbar);

            ActionBar bar = getSupportActionBar();
            if (bar != null) {
                bar.setHomeButtonEnabled(true);
                bar.setDisplayHomeAsUpEnabled(true);
                bar.setDisplayShowTitleEnabled(true);

                // Устанавливаем иконку "назад" с правильным цветом
                Drawable backIcon = AppCompatResources.getDrawable(this, R.drawable.abc_ic_ab_back);
                if (backIcon != null) {
                    backIcon = backIcon.mutate();
                    // Берём цвет заголовка из темы — для белой темы это чёрный, для тёмных — белый
                    int iconColor = ta.getColor(R.styleable.Theme_windowTitleTextColor,
                            ContextCompat.getColor(this, R.color.white));
                    backIcon.setTint(iconColor);
                    bar.setHomeAsUpIndicator(backIcon);
                }
            }

            ImageView imageIcon = findViewById(R.id.imageIcon);
            Drawable animatedIcon = eventsData.getPreferences_IconAnimated(this);
            if (animatedIcon != null) {
                imageIcon.setImageDrawable(animatedIcon);
                if (animatedIcon instanceof android.graphics.drawable.Animatable) {
                    android.graphics.drawable.Animatable animatable = (android.graphics.drawable.Animatable) animatedIcon;
                    imageIcon.post(animatable::start);
                    // Повторный запуск анимации по клику на иконку
                    imageIcon.setOnClickListener(v -> {
                        if (!animatable.isRunning()) {
                            animatable.start();
                        }
                    });
                }
            } else {
                imageIcon.setImageBitmap(eventsData.getPreferences_Icon());
            }


            //https://stackoverflow.com/questions/14652894/using-html-in-android-alert-dialog
            //https://commonsware.com/blog/Android/2010/05/26/html-tags-supported-by-textview.html
            //https://stackoverflow.com/a/21119027/4928833
            //https://stackoverflow.com/questions/3540739/how-to-programmatically-read-the-date-when-my-android-apk-was-built
            //https://stackoverflow.com/questions/37539949/detect-if-an-app-is-installed-from-play-store
            TextView txtInfo = findViewById(R.id.textVersionInfo);

            String buildDateStr = "--";
            try {
                Date buildDate = new Date(Long.parseLong(BuildConfig.BUILD_TIME));
                buildDateStr = AppDateUtils.getDateTimePreferable(buildDate, eventsData.preferences_date_format, eventsData.getContext(), eventsData.currentLocale);
            } catch (NumberFormatException ignored) { /**/ }
            txtInfo.setText(HtmlCompat.fromHtml(getString(
                    R.string.changelog_version,
                    BuildConfig.VERSION_NAME,
                    Integer.toString(BuildConfig.VERSION_CODE),
                    buildDateStr
                    ).concat(DeviceTools.getInstallerInfo(this, R.string.changelog_installer)), HtmlCompat.FROM_HTML_MODE_LEGACY)); //
            txtInfo.setMovementMethod(LinkMovementMethod.getInstance());
            txtInfo.setOnClickListener(v -> setDebug());

            StringBuilder sb = new StringBuilder();
            int color = ta.getColor(R.styleable.Theme_eventDateColor, 0); // почему-то #RRGGBB с webView не работает вообще - пустой экран
            sb.append(getString(R.string.changelog_header, Color.red(color) + "," + Color.green(color) + "," + Color.blue(color)));

            if (eventsData.isFeatureEnabled(Constants.FEATURE_ADV_INFO) || eventsData.preferences_debug_on) {

                if (eventsData.statTimeComputeDates > 0) {
                    sb.append(getString(R.string.stats_title));

                    sb.append(getString(R.string.stats_speed_title));
                    try {
                        if (eventsData.statTimeGetContactEvents > 0)
                            sb.append(getString(R.string.stats_speed_contacts, StringUtils.getHTMLColor(String.valueOf(Math.round(eventsData.statTimeGetContactEvents)), eventsData.statTimeGetContactEvents > Constants.TIME_SPEED_LOAD_CRITICAL ? R.color.dark_red : -1, eventsData.getContext()).replace(Constants.STRING_HASH, "")));
                        if (eventsData.statTimeGetCalendarEvents > 0)
                            sb.append(getString(R.string.stats_speed_calendar, StringUtils.getHTMLColor(String.valueOf(Math.round(eventsData.statTimeGetCalendarEvents)), eventsData.statTimeGetCalendarEvents > Constants.TIME_SPEED_LOAD_CRITICAL ? R.color.dark_red : -1, eventsData.getContext()).replace(Constants.STRING_HASH, "")));
                        if (eventsData.statTimeGetFileEvents > 0)
                            sb.append(getString(R.string.stats_speed_files, StringUtils.getHTMLColor(String.valueOf(Math.round(eventsData.statTimeGetFileEvents)), eventsData.statTimeGetFileEvents > Constants.TIME_SPEED_LOAD_CRITICAL ? R.color.dark_red : -1, eventsData.getContext()).replace(Constants.STRING_HASH, "")));
                        if (eventsData.statTimeUpdateWidgets > 0)
                            sb.append(getString(R.string.stats_speed_widgets, StringUtils.getHTMLColor(String.valueOf(Math.round(eventsData.statTimeUpdateWidgets)), eventsData.statTimeUpdateWidgets > Constants.TIME_SPEED_LOAD_CRITICAL ? R.color.dark_red : -1, eventsData.getContext()).replace(Constants.STRING_HASH, "")));
                        sb.append(getString(R.string.stats_speed_dates, StringUtils.getHTMLColor(String.valueOf(Math.round(eventsData.statTimeComputeDates)), eventsData.statTimeComputeDates > Constants.TIME_SPEED_LOAD_CRITICAL ? R.color.dark_red : -1, eventsData.getContext()).replace(Constants.STRING_HASH, "")));
                    } catch (Exception e) { /**/ }
                    sb.append(Constants.HTML_UL_END);
                }

                sb.append(getString(R.string.stats_counters_title));
                try {
                    if (eventsData.statContactsCount > 0)
                        sb.append(getString(R.string.stats_counters_contacts, eventsData.statContactsCount));
                    if (eventsData.statContactsTitleCount > 0)
                        sb.append(getString(R.string.stats_counters_titles, eventsData.statContactsTitleCount));
                    if (eventsData.statContactsOrganizationCount > 0)
                        sb.append(getString(R.string.stats_counters_organizations, eventsData.statContactsOrganizationCount));
                    if (eventsData.statContactsNicknameCount > 0)
                        sb.append(getString(R.string.stats_counters_nicknames, eventsData.statContactsNicknameCount));
                    if (eventsData.statContactsURLCount > 0)
                        sb.append(getString(R.string.stats_counters_URLs, eventsData.statContactsURLCount));
                    sb.append(getString(R.string.stats_counters_events, eventsData.statEventsCount));
                    if (eventsData.statContactsEventCount > 0)
                        sb.append(getString(R.string.stats_counters_contacts_events, eventsData.statContactsEventCount));
                    if (eventsData.statCalendarsEventCount > 0)
                        sb.append(getString(R.string.stats_counters_calendars_events, eventsData.statCalendarsEventCount));
                    if (eventsData.statFilesEventCount > 0)
                        sb.append(getString(R.string.stats_counters_files_events, eventsData.statFilesEventCount));
                    if (eventsData.statFavoriteEventsCount > 0)
                        sb.append(getString(R.string.stats_counters_favorite_events, eventsData.statFavoriteEventsCount));
                    if (eventsData.statActiveWidgets > 0)
                        sb.append(getString(R.string.stats_counters_widgets, eventsData.statActiveWidgets));
                    if (eventsData.statUnrecognizedEvents > 0)
                        sb.append(getString(R.string.stats_counters_unrecognized,
                                StringUtils.getHTMLColor(String.valueOf(eventsData.statUnrecognizedEvents), R.color.dark_red, eventsData.getContext()).replace(Constants.STRING_HASH, "")));
                    sb.append(Constants.HTML_UL_END);

                    if (!eventsData.statEventSources.isEmpty()) {
                        sb.append(getString(R.string.stats_counters_events_title));
                        for (Map.Entry<String, Integer> entry : eventsData.statEventSources.entrySet()) {
                            sb.append(Constants.HTML_LI).append(entry.getKey()).append(": ").append(entry.getValue());
                        }
                        sb.append(Constants.HTML_UL_END);
                    }
                } catch (Exception e) { /**/ }

                sb.append(getString(R.string.stats_permissions_title));
                try {

                    sb.append(getString(R.string.stats_permissions_accounts, ContextCompat.checkSelfPermission(this, Manifest.permission.GET_ACCOUNTS) == PackageManager.PERMISSION_GRANTED
                            ? StringUtils.getHTMLColor(getString(R.string.msg_on), R.color.green, eventsData.getContext()) : StringUtils.getHTMLColor(getString(R.string.msg_off), R.color.dark_red, eventsData.getContext())).replace(Constants.STRING_HASH, ""));

                    sb.append(getString(R.string.stats_permissions_contacts, ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED
                            ? StringUtils.getHTMLColor(getString(R.string.msg_on), R.color.green, eventsData.getContext()) : StringUtils.getHTMLColor(getString(R.string.msg_off), R.color.dark_red, eventsData.getContext())).replace(Constants.STRING_HASH, ""));

                    sb.append(getString(R.string.stats_permissions_calendar, !DeviceTools.checkNoCalendarAccess(eventsData.getContext())
                            ? StringUtils.getHTMLColor(getString(R.string.msg_on), R.color.green, eventsData.getContext()) : StringUtils.getHTMLColor(getString(R.string.msg_off), R.color.dark_red, eventsData.getContext())).replace(Constants.STRING_HASH, ""));

                    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                        sb.append(getString(R.string.stats_permissions_files, !DeviceTools.checkNoStorageAccess(this)
                                ? StringUtils.getHTMLColor(getString(R.string.msg_on), R.color.green, eventsData.getContext()) : StringUtils.getHTMLColor(getString(R.string.msg_off), R.color.dark_red, eventsData.getContext())).replace(Constants.STRING_HASH, ""));
                    }

                    sb.append(getString(R.string.stats_permissions_notifications_on, NotificationManagerCompat.from(this).areNotificationsEnabled()
                            ? StringUtils.getHTMLColor(getString(R.string.msg_on), R.color.green, eventsData.getContext()) : StringUtils.getHTMLColor(getString(R.string.msg_off), R.color.dark_red, eventsData.getContext())).replace(Constants.STRING_HASH, ""));

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        sb.append(getString(R.string.stats_permissions_post_notifications, ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
                                ? StringUtils.getHTMLColor(getString(R.string.msg_on), R.color.green, eventsData.getContext()) : StringUtils.getHTMLColor(getString(R.string.msg_off), R.color.dark_red, eventsData.getContext())).replace(Constants.STRING_HASH, ""));
                    }

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        sb.append(getString(R.string.stats_permissions_wakelock, ContextCompat.checkSelfPermission(this, Manifest.permission.WAKE_LOCK) == PackageManager.PERMISSION_GRANTED
                                ? StringUtils.getHTMLColor(getString(R.string.msg_on), R.color.green, eventsData.getContext()) : StringUtils.getHTMLColor(getString(R.string.msg_off), R.color.dark_red, eventsData.getContext())).replace(Constants.STRING_HASH, ""));
                    }

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        sb.append(getString(R.string.stats_permissions_schedule_exact_alarm, DeviceTools.checkCanExactAlarm(this
                        )
                                ? StringUtils.getHTMLColor(getString(R.string.msg_on), R.color.green, eventsData.getContext()) : StringUtils.getHTMLColor(getString(R.string.msg_off), R.color.dark_red, eventsData.getContext())).replace(Constants.STRING_HASH, ""));
                    } else {
                        sb.append(getString(R.string.stats_permissions_battery, !DeviceTools.checkNoBatteryOptimization(this)
                                ? StringUtils.getHTMLColor(getString(R.string.msg_on), R.color.dark_red, eventsData.getContext()) : StringUtils.getHTMLColor(getString(R.string.msg_off), R.color.green, eventsData.getContext())).replace(Constants.STRING_HASH, ""));
                    }

                    if (DeviceTools.isXiaomi()) {
                        final DeviceTools.MIUIAutoStartState state = DeviceTools.getMIUIAutoStartState(this);
                        sb.append(getString(R.string.stats_permissions_xiaomi_autostart,
                                state == DeviceTools.MIUIAutoStartState.ENABLED ? StringUtils.getHTMLColor(getString(R.string.msg_on), R.color.green, eventsData.getContext()) :
                                        state == DeviceTools.MIUIAutoStartState.DISABLED  ? StringUtils.getHTMLColor(getString(R.string.msg_off), R.color.dark_red, eventsData.getContext()) :
                                                StringUtils.getHTMLColor(getString(R.string.msg_unknown), -1, eventsData.getContext())).replace(Constants.STRING_HASH, ""));
                    }

                    final DisplayMetrics displayMetrics = getResources().getDisplayMetrics();
                    sb.append(getString(R.string.stats_permissions_device, Build.BRAND, Build.MODEL));
                    sb.append(getString(R.string.stats_permissions_os, Build.VERSION.RELEASE, Build.VERSION.SDK_INT));
                    sb.append(getString(R.string.stats_permissions_display, displayMetrics.heightPixels,
                            displayMetrics.widthPixels, displayMetrics.densityDpi, displayMetrics.density));

                } catch (Exception e) { /**/ }
                sb.append(Constants.HTML_UL_END);

            }

            //Change log
            //todo: когда количество строк превысит 700
            // https://stackoverflow.com/questions/3522181/should-i-be-using-something-other-than-getresource-getstringarray-to-populat
            String[] arrChangeLog;
            try {
                arrChangeLog = eventsData.getResources().getStringArray(R.array.changelog);
            } catch (Resources.NotFoundException e) {
                arrChangeLog = new String[]{};
            }

            if (arrChangeLog.length > 0) {

                sb.append(getString(R.string.changelog_title));
                boolean insideVersion = false;
                for (String strChange : arrChangeLog) {

                    if (strChange.startsWith(Constants.STRING_2HASH)) {

                        //Заголовок (или крупная надпись)
                        if (insideVersion) {
                            sb.append(Constants.HTML_UL_END);
                            insideVersion = false;
                        }
                        sb.append(Constants.HTML_H2_START);
                        sb.append(strChange.substring(Constants.STRING_2HASH.length()));
                        sb.append(Constants.HTML_H2_END);

                    } else if (strChange.startsWith(Constants.STRING_HASH)) {

                        //Заголовок версии
                        if (insideVersion) {
                            sb.append(Constants.HTML_UL_END);
                            insideVersion = false;
                        }
                        sb.append(getString(R.string.changelog_release_title, strChange.substring(1)));

                    } else {

                        //Пункт изменений в версии
                        sb.append(Constants.HTML_LI).append(strChange.replace("\n", Constants.HTML_BR));
                        insideVersion = true;

                    }
                }
                if (insideVersion) sb.append(Constants.HTML_UL_END);

                //Отступ в самом низу списка
                if (DeviceTools.isEdgeToEdge())
                    if (DeviceTools.isButtonNavigation(this)) {
                        sb.append(Constants.HTML_BR).append(Constants.HTML_BR).append(Constants.HTML_BR);
                    } else {
                        sb.append(Constants.HTML_BR);
                    }

            }
            sb.append("</body></html>");

            WebView webView = findViewById(R.id.webView);
            if (webView != null) {
                webView.setVerticalScrollBarEnabled(true);
                webView.setBackgroundColor(Color.TRANSPARENT);
                webView.loadData(sb.toString(), Constants.CHARSET_HTML_UTF_8, Constants.CHARSET_UTF_8);

                //https://stackoverflow.com/questions/5107651/android-disable-text-selection-in-a-webview
                webView.setOnLongClickListener(v -> true);
                webView.setLongClickable(false);
            }

            //Кнопки
            findViewById(R.id.buttonMail).setOnClickListener(view -> {
                try {
                    startActivity(new Intent(Intent.ACTION_SENDTO, Uri.parse(Constants.MAILTO_TEMPLATE +
                            getString(R.string.app_name) + "%20" + BuildConfig.VERSION_NAME + " (" + BuildConfig.VERSION_CODE + ")")));
                } catch (RuntimeException e) { /**/ }
                finish();
            });

            findViewById(R.id.buttonRate).setOnClickListener(view -> {
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(Constants.STORE_LINK_GOOGLE_MARKET + BuildConfig.APPLICATION_ID)));
                } catch (ActivityNotFoundException e) {
                    try {
                        startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(Constants.STORE_LINK_PLAY_MARKET + BuildConfig.APPLICATION_ID)));
                    } catch (ActivityNotFoundException e2) { /**/ }
                }
                finish();
            });

            int installedFrom = 0;
            Button button4PDA = findViewById(R.id.button4PDA);
            button4PDA.setOnClickListener(view -> {
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(Constants.STORE_LINK_4PDA)));
                } catch (ActivityNotFoundException e) { /**/ }
                finish();
            });

            String contentDescription = "";
            Drawable storeDrawable = null;
            String storeLink = "";
            String installerInfo = DeviceTools.getInstallerInfo(this, 0);
            switch (installerInfo) {
                case Constants.STORE_NAME_HUAWEI:
                    contentDescription = getString(R.string.hint_Rate_OtherAppStore, installerInfo);
                    storeDrawable = AppCompatResources.getDrawable(this, R.drawable.ic_huawei_appgallery);
                    storeLink = Constants.STORE_LINK_HUAWEI;
                    installedFrom = 1;
                    break;
                case Constants.STORE_NAME_RUSTORE:
                    contentDescription = getString(R.string.hint_Rate_OtherAppStore, installerInfo);
                    storeDrawable = AppCompatResources.getDrawable(this, R.drawable.ic_rustore);
                    storeLink = Constants.STORE_LINK_RUSTORE;
                    installedFrom = 2;
                    break;
                case Constants.STORE_NAME_SAMSUNG:
                    contentDescription = getString(R.string.hint_Rate_OtherAppStore, installerInfo);
                    storeDrawable = AppCompatResources.getDrawable(this, R.drawable.ic_samsung);
                    storeLink = Constants.STORE_LINK_SAMSUNG;
                    installedFrom = 3;
                    break;
            }
            if (installedFrom > 0) {
                RelativeLayout.LayoutParams params = (RelativeLayout.LayoutParams) button4PDA.getLayoutParams();
                params.addRule(RelativeLayout.END_OF, R.id.centerPoint);
                params.leftMargin = ImageUtils.Dip2Px(getResources(), 5);
                button4PDA.setLayoutParams(params);

                Button buttonOtherAppStore = findViewById(R.id.buttonOtherAppStore);
                String finalStoreLink = storeLink;
                buttonOtherAppStore.setOnClickListener(view -> {
                    try {
                        startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(finalStoreLink)));
                    } catch (ActivityNotFoundException e) { /**/ }
                    finish();
                });
                buttonOtherAppStore.setContentDescription(contentDescription);
                buttonOtherAppStore.setCompoundDrawablesWithIntrinsicBounds(storeDrawable, null, null, null);
                buttonOtherAppStore.setVisibility(View.VISIBLE);

            }

        } catch (Exception e) {
            Log.e(TAG, e.getMessage(), e);
            ToastExpander.showDebugMsg(this, StringUtils.getMethodName(3) + ": " + e);
        } finally {
            if (ta != null) ta.recycle();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        eventsData.initLanguage(this);
        if (!localeAtCreate.equals(eventsData.currentLocale)) {
            recreate();
        }
    }

    @Override
    public void onBackPressed() {
        if (isTaskRoot()) {
            Intent intent = ContactsEvents.getInstance().getMainActivityIntent(this);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        } else {
            super.onBackPressed();
        }
    }

    @Override
    public boolean onOptionsItemSelected(@androidx.annotation.NonNull android.view.MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            onBackPressed();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    public void setDebug() {

        try {

            counterClicks++;
            eventsData = ContactsEvents.getInstance();

            if (counterClicks == 3 || counterClicks == 4) {

                if (mToast != null) mToast.cancel();
                mToast = Toast.makeText(this, getString(R.string.pref_Debug_On_hint,
                        5 - counterClicks,
                        (5 - counterClicks) > 1 ? getString(R.string.msg_plural_postfix) : "",
                        getString(!eventsData.preferences_debug_on ? R.string.msg_on : R.string.msg_off)
                ), Toast.LENGTH_SHORT);
                mToast.show();

            } else if (counterClicks > 4) {

                counterClicks = 0;
                SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(this);
                if (eventsData != null && preferences != null) {
                    eventsData.preferences_debug_on = !eventsData.preferences_debug_on;
                    preferences
                            .edit()
                            .putBoolean(getString(R.string.pref_Help_Debug_On_key), eventsData.preferences_debug_on)
                            .apply();
                    this.recreate();
                    if (mToast != null) mToast.cancel();
                    mToast = Toast.makeText(this, getString(R.string.pref_Debug_On_title).concat(": ").concat(getString(eventsData.preferences_debug_on ? R.string.msg_on : R.string.msg_off)), Toast.LENGTH_SHORT);
                    mToast.show();
                }
            }

        } catch (Exception e) {
            Log.e(TAG, e.getMessage(), e);
            ToastExpander.showDebugMsg(this, StringUtils.getMethodName(3) + ": " + e);
        }
    }

}
