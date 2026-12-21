package com.aila.quicktrack.ui.i18n

import androidx.compose.runtime.staticCompositionLocalOf
import com.aila.quicktrack.data.AppColorScheme
import com.aila.quicktrack.data.AppLanguage

data class AppStrings(
    val appName: String,
    val menuDesc: String,
    val closeDesc: String,
    val backDesc: String,
    val menuSetting: String,
    val menuExport: String,
    val menuImport: String,
    val menuAbout: String,
    val createFirstTrack: String,
    val createTrackFab: String,
    val dialogNameTrackTitle: String,
    val dialogEditTrackTitle: String,
    val dialogTrackNamePlaceholder: String,
    val actionCancel: String,
    val actionConfirm: String,
    val actionDone: String,
    val actionRespond: String,
    val actionEdit: String,
    val actionUndoLast: String,
    val actionRedoUndone: String,
    val actionDelete: String,
    val actionUndo: String,
    val deleteTrackConfirmMessage: String,
    val trackDeletedSnackbar: (String) -> String,
    val exportConfirmMessage: String,
    val lastResponseNever: String,
    val lastResponseToday: String,
    val lastResponseDaysAgo: (Long) -> String,
    val settingsThemeTitle: String,
    val settingsColorSchemeTitle: String,
    val dialogChooseColorSchemeTitle: String,
    val settingsLanguageTitle: String,
    val settingsAnimationSpeedTitle: String,
    val themeSystem: String,
    val themeLight: String,
    val themeDark: String,
    val colorSchemeName: (AppColorScheme) -> String,
    val languageChinese: String,
    val languageEnglish: String,
    val importPickerHint: String,
    val exportSuccess: (String) -> String,
    val exportFailed: (String) -> String,
    val importSuccess: (Int, Int) -> String,
    val importFailed: (String) -> String,
    val unknownError: String,
    val storagePermissionDenied: String,
    val invalidCsvFormat: String,
    val aboutDescription: String,
    val aboutVersionLabel: String,
    val aboutPackageLabel: String
)

private val ChineseStrings = AppStrings(
    appName = "Quick Track",
    menuDesc = "菜单",
    closeDesc = "关闭",
    backDesc = "返回",
    menuSetting = "设置",
    menuExport = "导出轨道数据",
    menuImport = "导入轨道数据",
    menuAbout = "关于",
    createFirstTrack = "新建一个轨道",
    createTrackFab = "新建轨道",
    dialogNameTrackTitle = "命名此轨道",
    dialogEditTrackTitle = "编辑此轨道",
    dialogTrackNamePlaceholder = "例如：洗澡、买奶茶、洗床单",
    actionCancel = "取消",
    actionConfirm = "确认",
    actionDone = "完成",
    actionRespond = "响应",
    actionEdit = "编辑轨道",
    actionUndoLast = "撤销上次响应",
    actionRedoUndone = "恢复撤销的响应",
    actionDelete = "删除轨道",
    actionUndo = "撤销",
    deleteTrackConfirmMessage = "此操作将删除该轨道，是否继续？",
    trackDeletedSnackbar = { name -> "已删除“$name”" },
    exportConfirmMessage = "这将创建一个.csv文件到下载文件夹内，是否继续？",
    lastResponseNever = "（尚未响应）",
    lastResponseToday = "（上次响应是在今天）",
    lastResponseDaysAgo = { days -> "（上次响应是在${days}天前）" },
    settingsThemeTitle = "主题",
    settingsColorSchemeTitle = "配色",
    dialogChooseColorSchemeTitle = "选择配色",
    settingsLanguageTitle = "语言",
    settingsAnimationSpeedTitle = "动画速率",
    themeSystem = "跟随系统",
    themeLight = "浅色",
    themeDark = "深色",
    colorSchemeName = { scheme ->
        when (scheme) {
            AppColorScheme.DEVICE_DYNAMIC -> "设备默认"
            AppColorScheme.VIOLET -> "紫藤"
            AppColorScheme.OCEAN -> "海洋"
            AppColorScheme.FOREST -> "森林"
            AppColorScheme.SUNSET -> "琥珀"
            AppColorScheme.SAKURA -> "樱粉"
            AppColorScheme.TEAL -> "青岚"
            AppColorScheme.TERRACOTTA -> "陶土"
        }
    },
    languageChinese = "中文",
    languageEnglish = "English",
    importPickerHint = "选择受Quick Track支持的.csv文件",
    exportSuccess = { fileName -> "已导出至 Downloads/Quick_Track/$fileName" },
    exportFailed = { reason -> "导出失败：$reason" },
    importSuccess = { tracks, records -> "已导入 $tracks 条轨道，共 $records 条记录" },
    importFailed = { reason -> "导入失败：$reason" },
    unknownError = "未知错误",
    storagePermissionDenied = "未授予存储写入权限",
    invalidCsvFormat = "格式无效",
    aboutDescription = "记录固定周期发生的日常事件，用直观的时间轨道与周期预测帮助你轻松回溯每一次响应。",
    aboutVersionLabel = "版本",
    aboutPackageLabel = "应用包名"
)

private val EnglishStrings = AppStrings(
    appName = "Quick Track",
    menuDesc = "Menu",
    closeDesc = "Close",
    backDesc = "Back",
    menuSetting = "Setting",
    menuExport = "Export track data",
    menuImport = "Import track data",
    menuAbout = "About",
    createFirstTrack = "Create a track",
    createTrackFab = "New track",
    dialogNameTrackTitle = "Name this track",
    dialogEditTrackTitle = "Edit track",
    dialogTrackNamePlaceholder = "e.g. Shower, Milk tea, Laundry",
    actionCancel = "Cancel",
    actionConfirm = "Confirm",
    actionDone = "Done",
    actionRespond = "Respond",
    actionEdit = "Edit track",
    actionUndoLast = "Undo last response",
    actionRedoUndone = "Restore undone response",
    actionDelete = "Delete track",
    actionUndo = "Undo",
    deleteTrackConfirmMessage = "This will delete the track. Continue?",
    trackDeletedSnackbar = { name -> "Deleted \"$name\"" },
    exportConfirmMessage = "This will create a .csv file in the Downloads folder. Continue?",
    lastResponseNever = "(No responses yet)",
    lastResponseToday = "(Last responded today)",
    lastResponseDaysAgo = { days ->
        if (days == 1L) "(Last responded 1 day ago)" else "(Last responded $days days ago)"
    },
    settingsThemeTitle = "Theme",
    settingsColorSchemeTitle = "Color palette",
    dialogChooseColorSchemeTitle = "Choose color palette",
    settingsLanguageTitle = "Language",
    settingsAnimationSpeedTitle = "Animation speed",
    themeSystem = "Follow system",
    themeLight = "Light",
    themeDark = "Dark",
    colorSchemeName = { scheme ->
        when (scheme) {
            AppColorScheme.DEVICE_DYNAMIC -> "Device"
            AppColorScheme.VIOLET -> "Violet"
            AppColorScheme.OCEAN -> "Ocean"
            AppColorScheme.FOREST -> "Forest"
            AppColorScheme.SUNSET -> "Amber"
            AppColorScheme.SAKURA -> "Sakura"
            AppColorScheme.TEAL -> "Teal"
            AppColorScheme.TERRACOTTA -> "Terracotta"
        }
    },
    languageChinese = "中文",
    languageEnglish = "English",
    importPickerHint = "Select a .csv file supported by Quick Track",
    exportSuccess = { fileName -> "Exported to Downloads/Quick_Track/$fileName" },
    exportFailed = { reason -> "Export failed: $reason" },
    importSuccess = { tracks, records -> "Imported $tracks track(s), $records record(s)" },
    importFailed = { reason -> "Import failed: $reason" },
    unknownError = "Unknown error",
    storagePermissionDenied = "Storage write permission denied",
    invalidCsvFormat = "Invalid CSV format",
    aboutDescription = "Track recurring everyday events with an interactive timeline and smart cycle prediction so you never forget when you last did them.",
    aboutVersionLabel = "Version",
    aboutPackageLabel = "Package"
)

fun stringsFor(language: AppLanguage): AppStrings = when (language) {
    AppLanguage.ZH -> ChineseStrings
    AppLanguage.EN -> EnglishStrings
}

val LocalAppStrings = staticCompositionLocalOf<AppStrings> { ChineseStrings }
