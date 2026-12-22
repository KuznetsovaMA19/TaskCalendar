# TaskCalendar

Приложение «Календарь задач» для Android.

## Функционал (в разработке)
- Список задач
- Добавление и редактирование
- Календарное представление
- Напоминания

## Технологии
- Kotlin
- Room
- MVVM
- Coroutines / Flow

## Сборка
Открыть проект в Android Studio, нажать Run.

## Отчеты и скриншоты (Этапы 1-6)

- [Отчет по этапам 1-6](reports/reports.md)
- [Схема экранов](reports/Shema.jpg)
- [Схема архитектуры](reports/architecture.png)
- **Скриншоты работы приложения:**
    - Главный экран (список из базы данных): ![Главный экран](reports/screen_main.png)
    - Экран деталей задачи: ![Экран деталей](reports/screen_detail1.png)
    - Скриншот повернутого экрана ![Повернутый экран](reports/screen_mvvm_landscape.png)
    - Форма создания задачи:  
          ![Форма создания](reports/screen_add_task.png)
    - Выбор даты и времени:  
      ![Выбор даты](reports/screen_date_picker.png)
    - Валидация пустого названия:  
      ![Ошибка валидации](reports/screen_validation_error.png)
    - Удаление свайпом с подтверждением:  
      ![Удаление свайпом](reports/screen_swipe_delete.png)
    - Календарь и задачи выбранного дня:  
      ![Календарь](reports/screen_calendar.png)
    - Системное уведомление о задаче:  
      ![Уведомление](reports/screen_notification.png)
