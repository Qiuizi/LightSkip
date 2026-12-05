package app.qi.qingtiao;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class UpdateSourcesTest {
    private static final String VALID_SHA = "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855";
    private static final String REPO_APK =
            "https://github.com/Qiuizi/LightSkip/releases/download/v1.0.1/LightSkip-1.0.1.apk";

    private static UpdateInfo info(String apkUrl, String mirror) {
        return new UpdateInfo(101, "1.0.1", apkUrl, mirror, VALID_SHA, 0L,
                "https://github.com/Qiuizi/LightSkip/releases/latest", "");
    }

    @Test
    public void metadataUrlsAreHttpsAndInOrder() {
        List<String> urls = AppUpdater.metadataUrls();
        assertEquals(5, urls.size());
        assertEquals("https://qiuizi.github.io/LightSkip/update.json", urls.get(0));
        assertEquals("https://cdn.jsdelivr.net/gh/Qiuizi/LightSkip@main/docs/update.json", urls.get(1));
        assertEquals("https://fastly.jsdelivr.net/gh/Qiuizi/LightSkip@main/docs/update.json", urls.get(2));
        assertEquals("https://raw.githubusercontent.com/Qiuizi/LightSkip/main/docs/update.json", urls.get(3));
        assertEquals(AppUpdater.FALLBACK_GITHUB_API_URL, urls.get(4));
        assertEquals("https://api.github.com/repos/Qiuizi/LightSkip/releases/latest", urls.get(4));
        for (String url : urls) {
            assertTrue(UpdateInfo.isHttpsUrl(url));
        }
    }

    @Test
    public void apkCandidatesAddMirrorsForRepoRelease() {
        List<String> candidates = AppUpdater.apkCandidateUrls(info(REPO_APK, ""));
        assertEquals(Arrays.asList(
                REPO_APK,
                "https://ghfast.top/" + REPO_APK,
                "https://gh-proxy.com/" + REPO_APK), candidates);
    }

    @Test
    public void apkCandidatesPutMirrorSecond() {
        String mirror = "https://cloudfitness.top/lightskip/LightSkip-1.0.1.apk";
        List<String> candidates = AppUpdater.apkCandidateUrls(info(REPO_APK, mirror));
        assertEquals(Arrays.asList(
                REPO_APK,
                mirror,
                "https://ghfast.top/" + REPO_APK,
                "https://gh-proxy.com/" + REPO_APK), candidates);
    }

    @Test
    public void apkCandidatesSkipThirdPartyForForeignUrl() {
        String foreign = "https://example.com/downloads/LightSkip.apk";
        List<String> candidates = AppUpdater.apkCandidateUrls(info(foreign, ""));
        assertEquals(Collections.singletonList(foreign), candidates);
    }

    @Test
    public void apkCandidatesDeduplicate() {
        List<String> candidates = AppUpdater.apkCandidateUrls(info(REPO_APK, REPO_APK));
        assertEquals(Arrays.asList(
                REPO_APK,
                "https://ghfast.top/" + REPO_APK,
                "https://gh-proxy.com/" + REPO_APK), candidates);
    }

    @Test
    public void apkCandidatesIgnoreNonHttpsMirror() {
        List<String> candidates = AppUpdater.apkCandidateUrls(
                info(REPO_APK, "http://mirror.example.com/LightSkip.apk"));
        assertEquals(3, candidates.size());
        assertEquals(REPO_APK, candidates.get(0));
        for (String url : candidates) {
            assertTrue(UpdateInfo.isHttpsUrl(url));
        }
    }

    @Test
    public void versionCodeFromTagUsesProjectConvention() {
        assertEquals(101, UpdateInfo.parseVersionCodeFromTagOrBody("v1.0.1", null, 50));
        assertEquals(123, UpdateInfo.parseVersionCodeFromTagOrBody("v1.2.3", null, 50));
        assertEquals(101, UpdateInfo.parseVersionCodeFromTagOrBody("v1.0.10", null, 101));
        assertEquals(3, UpdateInfo.parseVersionCodeFromTagOrBody("v0.3.0", null, 50));
    }

    @Test
    public void bodyVersionCodeTakesPriority() {
        assertEquals(205, UpdateInfo.parseVersionCodeFromTagOrBody("v9.9.9", "versionCode: 205", 1));
    }

    @Test
    public void certDigestsMatchIgnoresOrder() {
        assertTrue(AppUpdater.certDigestsMatch(
                Arrays.asList("aa", "bb"), Arrays.asList("bb", "aa")));
    }

    @Test
    public void certDigestsMatchRejectsDifferentOrEmpty() {
        assertFalse(AppUpdater.certDigestsMatch(
                Arrays.asList("aa", "bb"), Arrays.asList("aa", "cc")));
        assertFalse(AppUpdater.certDigestsMatch(
                Arrays.asList("aa"), Collections.<String>emptyList()));
        assertFalse(AppUpdater.certDigestsMatch(null, Arrays.asList("aa")));
        assertFalse(AppUpdater.certDigestsMatch(Collections.<String>emptyList(),
                Collections.<String>emptyList()));
    }
}
