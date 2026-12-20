# Contributing to LauncherDX

Thanks for wanting to help. LauncherDX is a small personal project, so this page
is short. Please also read the [Code of Conduct](CODE_OF_CONDUCT.md).

LauncherDX started as a fork of [Lawnchair](https://github.com/LawnchairLauncher/lawnchair)
and is now maintained on its own. Questions and bug reports belong **here**, not
with the Lawnchair team.

## Reporting a bug

Search the [issues](https://github.com/adegn73/launcherdx/issues) first. If it is
new, open an issue and include:

- what you did, what happened, and what you expected;
- your phone model and Android version, and the LauncherDX version (Settings
  title, or About);
- for crashes or odd behaviour: the log from **About > Save log** (it ends up in
  your Downloads folder).

Logs can contain app names and other personal details. Read the file and remove
anything you do not want public before you attach it.

## Asking for a feature

Open an issue and describe the problem you want solved, not only the solution.
This is a hobby project: requests are welcome, but not every one will be built.
A feature that is mostly useful in a car, on the home screen or in the app drawer
is more likely to fit than something that turns LauncherDX into a different app.

## Sending a pull request

1. For anything bigger than a small fix, open an issue first so we agree on the
   idea before you spend time on it.
2. Make **one branch per change**, branched from `launcherdx`, and open the pull
   request against `launcherdx`. Keep it focused: one fix or feature per pull
   request is much easier to review than a mix.
3. Use a clear commit message (for example `fix(icons): ...` or `feat(drawer): ...`)
   that says what changed and why.
4. Describe in the pull request how you tested it: which phone or emulator,
   which Android version, what you tried.
5. Pull requests are merged with a merge commit by the maintainer.

Do not bundle unrelated changes, reformatting of untouched code, or
dependency updates into a feature pull request.

## Building

You need Android Studio (or a JDK 21 and the Android SDK) and Git.

```sh
git clone --recurse-submodules https://github.com/adegn73/launcherdx.git
cd launcherdx
./gradlew :assembleLawnWithQuickstepLauncherdxDebug
```

- The `platform_frameworks_libs_systemui` folder is a Git submodule. If it is
  empty, run `git submodule update --init`.
- The debug app installs as `dev.adegn73.launcherdx.debug` and sits beside a
  release install (`dev.adegn73.launcherdx`) without replacing it.
- If a build succeeds but the app crashes at once with a `NoSuchFieldError` for
  `$stable`, the build cache has restored stale output. Run
  `./gradlew clean --no-build-cache` and build again with `--no-build-cache`.
- Release builds (`:assembleLawnWithQuickstepLauncherdxRelease`) take about 10 to
  15 minutes.

The Kotlin and Java code keeps the old `app.lawnchair.*` package names on
purpose. Renaming them would make the project much harder to maintain and
would bring no benefit to users, so please do not send renaming pull requests.

## Testing your change

Please run your change on a real device or an emulator before you open a pull
request, and check that the app still starts and that Settings opens. Building
successfully is not enough. For changes to icons, backup and restore, the
dock or widgets, try the thing you changed and a few of the things around it.

## Other ways to help

- Try releases and report what you find, especially on phones and Android
  versions other than the maintainer's.
- Improve the README and the release notes.
- Answer questions in issues.

## Credit and licence

LauncherDX is licensed under the Apache License 2.0 (see [LICENSE.txt](LICENSE.txt)),
like Lawnchair. By sending a pull request you agree that your contribution is
released under the same licence. When you bring in code from another project (for example a fix from
Lawnchair), keep its author and say where it came from, for instance with
`git cherry-pick -x`.

## Security problems

Please do not open a public issue for a security problem. Use
[GitHub's private vulnerability reporting](https://github.com/adegn73/launcherdx/security/advisories/new)
for this repository.
