package org.transgram.update;

import android.app.Activity;
import android.os.Build;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.BuildConfig;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.messenger.browser.Browser;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Components.AlertsCreator;
import org.telegram.ui.Components.BulletinFactory;

import java.io.File;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Settings → Check for updates: asks GitHub for the latest TransGram release, shows its notes,
 * downloads the APK into the app's own folder, checks it against the release's SHA256SUMS and
 * hands it to Android's installer. Android itself refuses an APK signed with a different key.
 */
public final class UpdateUi {
    private static final String APK_MIME = "application/vnd.android.package-archive";

    private UpdateUi() {
    }

    /** The release this build was made from, e.g. "13.2.2-fix". */
    public static String currentRelease() {
        return BuildConfig.TG_RELEASE;
    }

    public static void check(BaseFragment fragment) {
        Activity activity = fragment.getParentActivity();
        if (activity == null) return;
        final AtomicBoolean cancelled = new AtomicBoolean();
        final AlertDialog spinner = new AlertDialog(activity, AlertDialog.ALERT_TYPE_SPINNER);
        spinner.setCanCancel(true);
        spinner.setOnCancelListener(d -> cancelled.set(true));
        spinner.showDelayed(300);
        final String current = currentRelease();
        new Thread(() -> {
            deleteOldDownloads(downloadDir()); // the APK from an earlier update is no longer needed
            GithubRelease found = null;
            try {
                found = new UpdateChecker(current).fetchLatest();
            } catch (Exception e) {
                FileLog.e(e);
            }
            final GithubRelease release = found;
            AndroidUtilities.runOnUIThread(() -> {
                dismiss(spinner);
                if (cancelled.get() || fragment.getParentActivity() == null) return;
                if (release == null) {
                    showFailed(fragment, R.string.TgUpdateCheckFailed, null);
                } else if (ReleaseVersion.isNewer(release.tagName, current)) {
                    showAvailable(fragment, release);
                } else {
                    // SettingsActivity lifts bulletins above the main tab bar (its Bulletin delegate).
                    BulletinFactory.of(fragment).createSimpleBulletin(R.raw.chats_infotip,
                        LocaleController.formatString(R.string.TgUpdateLatest, current)).show();
                }
            });
        }, "TransGramUpdateCheck").start();
    }

    private static void showAvailable(BaseFragment fragment, GithubRelease release) {
        Activity activity = fragment.getParentActivity();
        if (activity == null) return;
        ReleaseVersion latest = ReleaseVersion.parse(release.tagName);
        GithubRelease.Asset apk = release.apkAsset();
        StringBuilder message = new StringBuilder(LocaleController.formatString(R.string.TgUpdateCurrent, currentRelease()));
        String notes = GithubRelease.plainNotes(release.body, 1500);
        if (!notes.isEmpty()) message.append("\n\n").append(notes);
        message.append("\n\n").append(apk != null
            ? LocaleController.formatString(R.string.TgUpdateSize, AndroidUtilities.formatFileSize(apk.size))
            : LocaleController.getString(R.string.TgUpdateNoApk));

        AlertDialog.Builder b = new AlertDialog.Builder(activity);
        b.setTitle(LocaleController.formatString(R.string.TgUpdateAvailable, latest != null ? latest.display() : release.tagName));
        b.setMessage(message.toString());
        if (apk != null) {
            b.setPositiveButton(LocaleController.getString(R.string.TgUpdateDownload), (d, w) -> download(fragment, release, apk));
            b.setNeutralButton(LocaleController.getString(R.string.TgUpdateOpenPage), (d, w) -> openPage(activity, release));
        } else {
            b.setPositiveButton(LocaleController.getString(R.string.TgUpdateOpenPage), (d, w) -> openPage(activity, release));
        }
        b.setNegativeButton(LocaleController.getString(R.string.Cancel), null);
        fragment.showDialog(b.create());
    }

    private static void download(BaseFragment fragment, GithubRelease release, GithubRelease.Asset apk) {
        final Activity activity = fragment.getParentActivity();
        if (activity == null) return;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !activity.getPackageManager().canRequestPackageInstalls()) {
            // Ask before downloading 50 MB: Android must let TransGram install apps first.
            AlertsCreator.createApkRestrictedDialog(activity, null).show();
            return;
        }
        final AtomicBoolean cancelled = new AtomicBoolean();
        final AlertDialog progress = new AlertDialog(activity, AlertDialog.ALERT_TYPE_LOADING);
        progress.setMessage(LocaleController.getString(R.string.TgUpdateDownloading));
        progress.setCanCancel(true);
        progress.setOnCancelListener(d -> cancelled.set(true));
        progress.setNegativeButton(LocaleController.getString(R.string.Cancel), (d, w) -> {
            cancelled.set(true);
            dismiss(d);
        });
        progress.show();

        final File dir = downloadDir();
        final File dest = new File(dir, GithubRelease.safeFileName(apk.name));
        new Thread(() -> {
            Exception error = null;
            try {
                deleteOldDownloads(dir);
                if (!dir.isDirectory() && !dir.mkdirs()) throw new java.io.IOException("cannot create " + dir);
                UpdateChecker checker = new UpdateChecker(currentRelease());
                String sha256 = checker.fetchExpectedSha256(release, apk);
                checker.download(apk, sha256, dest, (done, total) -> {
                    final int percent = (int) (done * 100 / Math.max(1, total));
                    AndroidUtilities.runOnUIThread(() -> progress.setProgress(percent));
                }, cancelled::get);
            } catch (Exception e) {
                error = e;
                if (!(e instanceof UpdateChecker.CancelledException)) FileLog.e(e);
            }
            final Exception failure = error;
            AndroidUtilities.runOnUIThread(() -> {
                dismiss(progress);
                if (cancelled.get() || failure instanceof UpdateChecker.CancelledException) {
                    dest.delete();
                    return;
                }
                Activity a = fragment.getParentActivity();
                if (a == null) return;
                if (failure != null) {
                    showFailed(fragment, failure instanceof UpdateChecker.ChecksumException
                        ? R.string.TgUpdateChecksumFailed : R.string.TgUpdateDownloadFailed, release);
                } else {
                    AndroidUtilities.openForView(dest, dest.getName(), APK_MIME, a, null, false);
                }
            });
        }, "TransGramUpdateDownload").start();
    }

    private static void showFailed(BaseFragment fragment, int messageRes, GithubRelease release) {
        Activity activity = fragment.getParentActivity();
        if (activity == null) return;
        AlertDialog.Builder b = new AlertDialog.Builder(activity);
        b.setTitle(LocaleController.getString(R.string.TgCheckUpdates));
        b.setMessage(LocaleController.getString(messageRes));
        b.setPositiveButton(LocaleController.getString(R.string.OK), null);
        b.setNeutralButton(LocaleController.getString(R.string.TgUpdateOpenPage), (d, w) -> openPage(activity, release));
        fragment.showDialog(b.create());
    }

    private static void openPage(Activity activity, GithubRelease release) {
        String url = release != null && release.htmlUrl != null && release.htmlUrl.startsWith("https://github.com/")
            ? release.htmlUrl : UpdateChecker.RELEASES_PAGE;
        Browser.openUrl(activity, url);
    }

    /** Inside files/cache/, which the app's FileProvider already shares with the installer. */
    private static File downloadDir() {
        return new File(ApplicationLoader.applicationContext.getFilesDir(), "cache/updates");
    }

    private static void deleteOldDownloads(File dir) {
        File[] old = dir.listFiles();
        if (old == null) return;
        for (File f : old) {
            if (f.isFile()) f.delete();
        }
    }

    private static void dismiss(android.content.DialogInterface d) {
        try {
            d.dismiss();
        } catch (Exception ignore) {
        }
    }
}
