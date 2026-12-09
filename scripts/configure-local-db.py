#!/usr/bin/env python3
"""Сохраняет локальные настройки MySQL вне проекта с доступом только владельцу."""

import getpass
import os
from pathlib import Path


DEFAULT_URL = (
    "jdbc:mysql://localhost:3306/resume_assistant?useSSL=false&serverTimezone=UTC"
    "&useUnicode=true&characterEncoding=UTF-8"
)


def escape_property(value):
    result = []
    for index, character in enumerate(value):
        if character == "\\":
            result.append("\\\\")
        elif character == "\n":
            result.append("\\n")
        elif character == "\r":
            result.append("\\r")
        elif character == "\t":
            result.append("\\t")
        elif character in "=:#!" or (character == " " and index == 0):
            result.append("\\" + character)
        else:
            result.append(character)
    return "".join(result)


def main():
    url = input("JDBC URL [localhost/resume_assistant]: ").strip() or DEFAULT_URL
    user = input("Пользователь MySQL [root]: ").strip() or "root"
    password = getpass.getpass("Пароль MySQL (ввод скрыт; Enter, если пароля нет): ")

    folder = Path.home() / ".resume-assistant"
    folder.mkdir(mode=0o700, parents=True, exist_ok=True)
    os.chmod(folder, 0o700)
    destination = folder / "database.properties"
    temporary = folder / ".database.properties.tmp"
    contents = "\n".join(
        "{}={}".format(key, escape_property(value))
        for key, value in (("db.url", url), ("db.user", user), ("db.password", password))
    ) + "\n"

    descriptor = os.open(str(temporary), os.O_WRONLY | os.O_CREAT | os.O_TRUNC, 0o600)
    with os.fdopen(descriptor, "w", encoding="utf-8") as config_file:
        config_file.write(contents)
    os.chmod(temporary, 0o600)
    os.replace(temporary, destination)
    os.chmod(destination, 0o600)
    print("Настройки сохранены в {} (доступ только у вашего пользователя).".format(destination))


if __name__ == "__main__":
    main()
