# Deploying Bottled

Bottled is distributed as a signed APK through GitHub Releases, not the Play
Store. A version tag starts the GitHub Actions workflow in
`.github/workflows/release.yml`. The workflow builds and tests the release,
uploads the unsigned APK, then signs and publishes the APK in a separate job.
It also creates a GitHub build attestation and publishes generated release
notes. The workflow uses Android CLI to install its SDK packages. A failed step
prevents publication.

The application stays offline and does not check for updates. Users download
and install new releases themselves.

## Before the first release

You need:

- Access to this GitHub repository, including permission to manage Actions
  secrets, push tags, and create releases.
- Git and a JDK with `keytool` on a Linux machine.
- GitHub Actions enabled for the repository. The workflow needs `contents:
  write` permission to create a release; check repository or organization
  Actions policies if that permission is restricted.
- A safe place outside the repository to keep and back up the signing key and
  its passwords.

### 1. Create a signing key

Run the following command on Linux and answer the prompts:

```bash
keytool -genkeypair -v \
  -keystore "$HOME/bottled-release.jks" \
  -alias bottled \
  -keyalg RSA -keysize 4096 -validity 10000
```

Keep the keystore and its passwords private, and back them up securely. Do not
commit them or share them in issues. Use this same key for every release:
Android cannot install an APK signed by a different key over an existing
installation. Losing the key prevents future in-place updates for users of
that key.

### 2. Add GitHub Actions secrets

In the repository, open **Settings → Secrets and variables → Actions → New
repository secret** and add:

| Secret | Value |
| --- | --- |
| `ANDROID_KEYSTORE_BASE64` | The complete keystore encoded as Base64 |
| `ANDROID_KEYSTORE_PASSWORD` | The keystore password |
| `ANDROID_KEY_ALIAS` | The key alias, `bottled` in the example above |
| `ANDROID_KEY_PASSWORD` | The key password; use the keystore password if they are the same |

On Linux, print the encoded keystore as one line:

```bash
base64 -w 0 "$HOME/bottled-release.jks"; echo
```

Copy the output into `ANDROID_KEYSTORE_BASE64`. Treat it as a secret: Base64
is encoding, not encryption. Do not paste it into a public terminal log or
save it in the repository. GitHub does not display a secret's value after it
is saved.

## Publish a release

1. In `app/build.gradle.kts`, set `versionName` to the desired version and
   increase `versionCode` above **every version already distributed**. For
   example, after `1.0` with code `1`, use `1.0.1` with code `2`.
   `versionCode` must be a positive integer. The workflow does not check it
   against previous releases.
2. Review and test the changes. If you have the Android SDK and a compatible
   JDK installed locally, run the same build gates as the workflow:

   ```bash
   ./gradlew --no-daemon :app:testDebugUnitTest :app:lintRelease :app:assembleRelease
   ```

3. Commit the changes and push the branch, following the repository's normal
   review process. The commit that you tag must contain the release workflow
   and the intended version values.
4. Create and push a tag matching `versionName` exactly, prefixed with `v`.
   For version `1.0.1`:

   ```bash
   git tag v1.0.1
   git push origin v1.0.1
   ```

   Tags must contain numeric components separated by dots, such as `v1.0` or
   `v1.0.1`. Keep the tag and `versionName` aligned by manual review.
5. Open **Actions** on GitHub and inspect the **Release APK** run for the tag.
   When it succeeds, open **Releases** and confirm the release includes
   `Bottled_<version>.apk`, for example `Bottled_1.0.1.apk` for tag `v1.0.1`.
   If the repository is private, downloads require access to it.
6. Download the APK onto an Android 8.0 or newer device, allow installation
   from the downloading app if prompted, and manually check the app.

## Installing updates

Publish each update with a higher `versionCode`, the same application ID, and
the same signing key. Download the new APK from GitHub Releases and install it
over the existing app to preserve its data. Bottled does not notify users
about new versions.

A debug build normally uses a different signing key, so Android cannot update
it with the release APK. Removing an incompatible installation may remove its
local data; do not uninstall without understanding that consequence.

## If a release fails

Open the failed workflow run in **Actions** and read the failing step:

- **Version check:** the tag format or `versionName` does not match. Correct
  the version in a commit and use an appropriate new tag.
- **Tests, lint, or build:** fix the reported problem before tagging the
  corrected commit.
- **Signing:** confirm all four secrets, the keystore contents, alias, and
  passwords. After fixing secrets, rerun the failed workflow.
- **Publishing:** check Actions permissions and whether a release for that tag
  already exists. The workflow creates a new release; it does not overwrite one.

Do not replace an already distributed APK with another build under the same
version. Publish a new version with a higher `versionCode` instead.
