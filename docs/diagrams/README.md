# Діаграми курсової роботи «Рецептарій»

Джерела діаграм описано у форматі Mermaid (`.mmd`), растрові копії збережено у форматі PNG для інтеграції в пояснювальну записку.

| Файл | Призначення |
|---|---|
| `component-diagram.mmd` / `.png` | Діаграма компонентів системи (Android-клієнт, зовнішні API, сервер Ktor) |
| `sequence-cooking.mmd` / `.png` | Діаграма взаємодії (послідовності) основних користувацьких сценаріїв |
| `class-models.mmd` / `.png` | UML-діаграма класів доменної моделі даних |
| `class-architecture.mmd` / `.png` | UML-діаграма класів архітектурних шарів MVVM |
| `navigation-diagram.mmd` / `.png` | Схема структури меню та переходів Jetpack Navigation Compose |
| `er-local-db.mmd` / `.png` | ER-діаграма локальної реляційної бази даних Room (SQLite) |
| `data-sync-flow.mmd` / `.png` | Діаграма механізмів отримання та оновлення даних (Offline-First, TheMealDB, WorkManager) |
| `server-architecture.mmd` / `.png` | Архітектурна діаграма серверного модуля Ktor (`:server`) |
| `er-server-db.mmd` / `.png` | ER-діаграма серверної бази даних Exposed/SQLite (8 таблиць) |

## Оновлення діаграм

```bash
node render.js
```
