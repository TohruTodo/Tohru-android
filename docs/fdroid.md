# F-Droid packaging

Tohru is packaged for F-Droid from the public GitHub repository. F-Droid builds
and signs its own APK. The APK has a different signing key from the GitHub
release, so switching between the two installations requires an export and
import or a reinstall.

## Versioning

`version.properties` is the release source of truth:

```properties
versionName=1.2.0
versionCode=10200
```

The Gradle build uses the file only when the checked-out commit carries the
matching `v<versionName>` tag. Other builds use a development version name.
The release workflow rejects a tag that does not match the file.

`UpdateCheckMode: Tags` reads the same file from each release tag through
`UpdateCheckData`.

## Store texts

Fastlane metadata lives in `fastlane/metadata/android/`. Add screenshots from a
clean test repository to both locales before submitting.

## F-Droid metadata

The merge request targets the `fdroiddata` repository. A template is in
[fdroid/io.github.tohrutodo.tohru.yml](fdroid/io.github.tohrutodo.tohru.yml).

Before opening the merge request:

1. Create the matching release tag and GitHub release.
2. Replace `REPLACE_WITH_TAG_COMMIT` with the full commit SHA.
3. Confirm `versionCode` is higher than every published build.
4. Run `fdroid lint io.github.tohrutodo.tohru` and a local `fdroid build`.
5. Confirm the F-Droid build server supports the Gradle, AGP and compile SDK
   versions in the project.

## Inclusion notes

- F-Droid asks for at least three months of active development, unless the
  project has proven users or the maintainer has other apps in the repository.
- `MANAGE_EXTERNAL_STORAGE` is used only when the user chooses a repository
  folder outside app-private storage. The default repository stays inside app
  storage.
- The app declares no tracking, advertising, Google Play Services, or Firebase
  dependencies.
