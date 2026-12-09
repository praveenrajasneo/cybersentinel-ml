# Publish under praveenrajasneo

Publishing requires a GitHub session with permission to create a repository under `praveenrajasneo`. Changing a local Git author or repository URL does not grant that permission. Do not paste passwords, personal access tokens, or recovery codes into chat.

## Option 1: GitHub website (no CLI or plugin)

1. Sign into GitHub as `praveenrajasneo` in your browser.
2. Open https://github.com/new and confirm the Owner is `praveenrajasneo`.
3. Use repository name `cybersentinel-ml` and description `Academic Java project: explainable machine learning for synthetic network intrusion classification`.
4. Choose the visibility you want. Create the repository without generating a README, license, or .gitignore because this project already includes them.
5. Extract `cybersentinel-ml.zip`. On the empty repository page select **uploading an existing file**, or use **Add file → Upload files**.
6. Drag the contents of the extracted `cybersentinel-ml` folder into the upload area, preserving `src`, `data`, `web`, `docs`, `results`, `tools`, `.github`, and the root files. Include hidden `.gitignore` and `.github` files; use GitHub Desktop if the browser upload omits them. Do not upload the ZIP as the only repository file.
7. Commit the files with message `Add CyberSentinel ML academic Java project`.
8. Confirm the root shows `README.md` and `pom.xml`; check the **Actions** tab for the Java CI result.

The intended URL is `https://github.com/praveenrajasneo/cybersentinel-ml`. This document does not imply that URL already exists or that a publication succeeded.

## Option 2: GitHub Desktop

Sign into GitHub Desktop as `praveenrajasneo`. Choose **File → Add local repository**, select the project folder, and use the offered **create a repository here** option if needed. Keep the supplied files, make an initial commit if necessary, then choose **Publish repository**. Confirm the owner, repository name, and visibility before publishing.

## Option 3: CLI browser login

If you prefer the terminal, authenticate through the browser flow rather than entering a token in chat:

```sh
gh auth login --hostname github.com --git-protocol https --web
gh api user --jq .login
```

Continue only after the printed login is `praveenrajasneo`. From the project folder:

```sh
git init -b main
git add .
git commit -m "Add CyberSentinel ML academic Java project"
gh repo create praveenrajasneo/cybersentinel-ml --public --source . --remote origin --push
```

Use `--private` instead of `--public` if appropriate. Git may ask you to set an author name and email; choose an address associated with your GitHub account or its private noreply address. Authentication and commit author identity are separate settings.
