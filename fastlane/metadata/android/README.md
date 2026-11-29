# Store metadata

Texts follow the Fastlane layout. F-Droid reads them from the repository.

- `title.txt`: app name.
- `short_description.txt`: at most 80 characters.
- `full_description.txt`: at most 4000 characters.
- `changelogs/<versionCode>.txt`: at most 500 characters.
- `images/phoneScreenshots/`: release screenshots captured from a clean
  repository without personal data.

Add screenshots before submitting the F-Droid metadata. Changelog files must
match the version code in `version.properties`.
