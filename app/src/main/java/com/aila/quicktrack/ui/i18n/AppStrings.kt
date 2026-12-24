package com.aila.quicktrack.ui.i18n

import androidx.compose.runtime.staticCompositionLocalOf
import com.aila.quicktrack.data.AppColorScheme
import com.aila.quicktrack.data.AppLanguage
import com.aila.quicktrack.data.BarDensity
import com.aila.quicktrack.data.MinTimeUnit
import com.aila.quicktrack.data.TimeFormatMode
import com.aila.quicktrack.data.UpdateChannel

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
    val defaultTrackListName: String,
    val newTrackListTab: String,
    val dialogNewTrackListTitle: String,
    val dialogRenameTrackListTitle: String,
    val dialogTrackListPlaceholder: String,
    val actionDeleteList: String,
    val deleteListConfirmMessage: (String) -> String,
    val emptyStarredMessage: String,
    val favoriteDesc: String,
    val dialogNameTrackTitle: String,
    val dialogEditTrackTitle: String,
    val dialogTrackNamePlaceholder: String,
    val actionCancel: String,
    val actionConfirm: String,
    val actionDone: String,
    val actionRespond: String,
    val actionPin: String,
    val actionUnpin: String,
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
    val lastResponseElapsed: (MinTimeUnit, Long) -> String,
    val settingsThemeTitle: String,
    val settingsColorSchemeTitle: String,
    val dialogChooseColorSchemeTitle: String,
    val settingsLanguageTitle: String,
    val settingsAnimationSpeedTitle: String,
    val settingsMinTimeUnitTitle: String,
    val minTimeUnitLabel: (MinTimeUnit) -> String,
    val settingsTimeFormatTitle: String,
    val timeFormatLabel: (TimeFormatMode) -> String,
    val settingsBarDensityTitle: String,
    val barDensityLabel: (BarDensity) -> String,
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
    val aboutCheckUpdatesTitle: String,
    val aboutUpdateChannelTitle: String,
    val channelName: (UpdateChannel) -> String,
    val channelDescription: (UpdateChannel) -> String,
    val aboutNewVersionAvailable: String,
    val aboutVersionLabel: String,
    val aboutPackageLabel: String,
    val aboutViewProject: String,
    val aboutAuthor: String,
    val aboutSubmitFeedback: String,
    val openLinkFailed: String,
    val updateCheckingToast: String,
    val updateAlreadyLatestToast: String,
    val updateCheckFailedToast: (String) -> String,
    val updateDialogTitle: String,
    val updateDialogMessage: (String) -> String,
    val actionDownload: String,
    val updateDownloadFailed: (String) -> String,
    val updateInstallPermissionPrompt: String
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
    defaultTrackListName = "我的轨道",
    newTrackListTab = "新建轨道列表",
    dialogNewTrackListTitle = "新建轨道列表",
    dialogRenameTrackListTitle = "重命名轨道列表",
    dialogTrackListPlaceholder = "例如：生活、健康、工作",
    actionDeleteList = "删除轨道列表",
    deleteListConfirmMessage = { name -> "此操作将删除列表“$name”及其中的轨道，是否继续？" },
    emptyStarredMessage = "暂无收藏的轨道，点击卡片右上角星标即可收藏",
    favoriteDesc = "收藏",
    dialogNameTrackTitle = "命名此轨道",
    dialogEditTrackTitle = "编辑此轨道",
    dialogTrackNamePlaceholder = "例如：洗澡、买奶茶、洗床单",
    actionCancel = "取消",
    actionConfirm = "确认",
    actionDone = "完成",
    actionRespond = "响应",
    actionPin = "置顶",
    actionUnpin = "取消置顶",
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
    lastResponseElapsed = { unit, elapsed ->
        when (unit) {
            MinTimeUnit.YEAR -> if (elapsed <= 0L) "（上次响应是在今年）" else "（上次响应是在${elapsed}年前）"
            MinTimeUnit.MONTH -> if (elapsed <= 0L) "（上次响应是在本月）" else "（上次响应是在${elapsed}个月前）"
            MinTimeUnit.DAY -> if (elapsed <= 0L) "（上次响应是在今天）" else "（上次响应是在${elapsed}天前）"
            MinTimeUnit.HOUR -> if (elapsed <= 0L) "（上次响应是在1小时内）" else "（上次响应是在${elapsed}小时前）"
            MinTimeUnit.MINUTE -> if (elapsed <= 0L) "（上次响应是在1分钟内）" else "（上次响应是在${elapsed}分钟前）"
            MinTimeUnit.SECOND -> if (elapsed <= 0L) "（上次响应是在刚刚）" else "（上次响应是在${elapsed}秒前）"
        }
    },
    settingsThemeTitle = "主题",
    settingsColorSchemeTitle = "配色",
    dialogChooseColorSchemeTitle = "选择配色",
    settingsLanguageTitle = "语言",
    settingsAnimationSpeedTitle = "动画速率",
    settingsMinTimeUnitTitle = "显示的最小单位",
    minTimeUnitLabel = { unit ->
        when (unit) {
            MinTimeUnit.YEAR -> "年"
            MinTimeUnit.MONTH -> "月"
            MinTimeUnit.DAY -> "日"
            MinTimeUnit.HOUR -> "小时"
            MinTimeUnit.MINUTE -> "分钟"
            MinTimeUnit.SECOND -> "秒"
        }
    },
    settingsTimeFormatTitle = "时间显示方式",
    timeFormatLabel = { mode ->
        when (mode) {
            TimeFormatMode.HOUR_24 -> "24小时制"
            TimeFormatMode.HOUR_12 -> "12小时制"
        }
    },
    settingsBarDensityTitle = "响应柱密度",
    barDensityLabel = { density ->
        when (density) {
            BarDensity.SPARSE -> "更疏"
            BarDensity.DEFAULT -> "默认"
            BarDensity.DENSE -> "更密"
        }
    },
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
    aboutCheckUpdatesTitle = "检测更新",
    aboutUpdateChannelTitle = "更新渠道",
    channelName = { channel ->
        when (channel) {
            UpdateChannel.STABLE -> "Stable"
            UpdateChannel.BETA -> "Beta"
            UpdateChannel.ALPHA -> "Alpha"
        }
    },
    channelDescription = { channel ->
        when (channel) {
            UpdateChannel.STABLE -> "稳定版本，适合绝大多数人"
            UpdateChannel.BETA -> "测试版本，可能存在问题"
            UpdateChannel.ALPHA -> "初始版本，包含功能更新"
        }
    },
    aboutNewVersionAvailable = "有新版本",
    aboutVersionLabel = "版本",
    aboutPackageLabel = "应用包名",
    aboutViewProject = "查看项目",
    aboutAuthor = "关于作者",
    aboutSubmitFeedback = "提交反馈",
    openLinkFailed = "无法打开默认浏览器",
    updateCheckingToast = "正在检测版本",
    updateAlreadyLatestToast = "已是最新版本",
    updateCheckFailedToast = { reason -> "检测版本失败：$reason" },
    updateDialogTitle = "检测到新版本",
    updateDialogMessage = { apkName -> "检测到新版本${apkName}，是否下载？" },
    actionDownload = "下载",
    updateDownloadFailed = { reason -> "下载更新失败：$reason" },
    updateInstallPermissionPrompt = "请允许 Quick Track 安装未知应用后重试"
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
    defaultTrackListName = "My Tracks",
    newTrackListTab = "New list",
    dialogNewTrackListTitle = "New track list",
    dialogRenameTrackListTitle = "Rename track list",
    dialogTrackListPlaceholder = "e.g. Life, Health, Work",
    actionDeleteList = "Delete list",
    deleteListConfirmMessage = { name -> "Delete list \"$name\" and all tracks inside it?" },
    emptyStarredMessage = "No starred tracks yet. Tap the star icon on any card to favorite it.",
    favoriteDesc = "Favorite",
    dialogNameTrackTitle = "Name this track",
    dialogEditTrackTitle = "Edit track",
    dialogTrackNamePlaceholder = "e.g. Shower, Milk tea, Laundry",
    actionCancel = "Cancel",
    actionConfirm = "Confirm",
    actionDone = "Done",
    actionRespond = "Respond",
    actionPin = "Pin to top",
    actionUnpin = "Unpin",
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
    lastResponseElapsed = { unit, elapsed ->
        when (unit) {
            MinTimeUnit.YEAR -> when {
                elapsed <= 0L -> "(Last responded this year)"
                elapsed == 1L -> "(Last responded 1 year ago)"
                else -> "(Last responded $elapsed years ago)"
            }
            MinTimeUnit.MONTH -> when {
                elapsed <= 0L -> "(Last responded this month)"
                elapsed == 1L -> "(Last responded 1 month ago)"
                else -> "(Last responded $elapsed months ago)"
            }
            MinTimeUnit.DAY -> when {
                elapsed <= 0L -> "(Last responded today)"
                elapsed == 1L -> "(Last responded 1 day ago)"
                else -> "(Last responded $elapsed days ago)"
            }
            MinTimeUnit.HOUR -> when {
                elapsed <= 0L -> "(Last responded <1 hr ago)"
                elapsed == 1L -> "(Last responded 1 hr ago)"
                else -> "(Last responded $elapsed hrs ago)"
            }
            MinTimeUnit.MINUTE -> when {
                elapsed <= 0L -> "(Last responded <1 min ago)"
                elapsed == 1L -> "(Last responded 1 min ago)"
                else -> "(Last responded $elapsed mins ago)"
            }
            MinTimeUnit.SECOND -> when {
                elapsed <= 0L -> "(Last responded just now)"
                else -> "(Last responded ${elapsed}s ago)"
            }
        }
    },
    settingsThemeTitle = "Theme",
    settingsColorSchemeTitle = "Color palette",
    dialogChooseColorSchemeTitle = "Choose color palette",
    settingsLanguageTitle = "Language",
    settingsAnimationSpeedTitle = "Animation speed",
    settingsMinTimeUnitTitle = "Minimum display unit",
    minTimeUnitLabel = { unit ->
        when (unit) {
            MinTimeUnit.YEAR -> "Year"
            MinTimeUnit.MONTH -> "Month"
            MinTimeUnit.DAY -> "Day"
            MinTimeUnit.HOUR -> "Hour"
            MinTimeUnit.MINUTE -> "Minute"
            MinTimeUnit.SECOND -> "Second"
        }
    },
    settingsTimeFormatTitle = "Time display format",
    timeFormatLabel = { mode ->
        when (mode) {
            TimeFormatMode.HOUR_24 -> "24-hour"
            TimeFormatMode.HOUR_12 -> "12-hour"
        }
    },
    settingsBarDensityTitle = "Bar density",
    barDensityLabel = { density ->
        when (density) {
            BarDensity.SPARSE -> "Sparse"
            BarDensity.DEFAULT -> "Default"
            BarDensity.DENSE -> "Dense"
        }
    },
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
    aboutCheckUpdatesTitle = "Check for updates",
    aboutUpdateChannelTitle = "Update channel",
    channelName = { channel ->
        when (channel) {
            UpdateChannel.STABLE -> "Stable"
            UpdateChannel.BETA -> "Beta"
            UpdateChannel.ALPHA -> "Alpha"
        }
    },
    channelDescription = { channel ->
        when (channel) {
            UpdateChannel.STABLE -> "Stable releases, recommended for most users"
            UpdateChannel.BETA -> "Testing builds, may contain issues"
            UpdateChannel.ALPHA -> "Early builds with latest feature updates"
        }
    },
    aboutNewVersionAvailable = "New version",
    aboutVersionLabel = "Version",
    aboutPackageLabel = "Package",
    aboutViewProject = "View project",
    aboutAuthor = "About author",
    aboutSubmitFeedback = "Submit feedback",
    openLinkFailed = "Unable to open browser",
    updateCheckingToast = "Checking for updates...",
    updateAlreadyLatestToast = "Already up to date",
    updateCheckFailedToast = { reason -> "Update check failed: $reason" },
    updateDialogTitle = "New version found",
    updateDialogMessage = { apkName -> "New version $apkName is available. Download now?" },
    actionDownload = "Download",
    updateDownloadFailed = { reason -> "Update download failed: $reason" },
    updateInstallPermissionPrompt = "Please allow Quick Track to install unknown apps and try again"
)

fun stringsFor(language: AppLanguage): AppStrings = when (language) {
    AppLanguage.ZH -> ChineseStrings
    AppLanguage.EN -> EnglishStrings
}

val LocalAppStrings = staticCompositionLocalOf<AppStrings> { ChineseStrings }
