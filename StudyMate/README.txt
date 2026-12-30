StudyMate | Offline Java study planner

Extract the ZIP first. Open the StudyMate folder.
Windows users can double-click Run.bat. On any desktop with Java 17+
and Swing, open a terminal in this folder and run

java -jar StudyMate.jar

If Java is missing, install a desktop JDK 17 or newer. Check with java -version.
No external libraries, database, account or internet access are needed.

Getting started
1. Open My profile, enter your name and save.
2. Under Subjects, add a course and its total number of topics.
   + Topic marks one more complete. Edit corrects counts or records scores.
3. Add sessions on the Timetable. Dates use YYYY-MM-DD, times use HH:mm.
4. Add tasks, assignments and exams. Use Done or Undo to change status.
   The dashboard previews three items and three subjects. See each tab for all items.
5. Start a 25-minute focus session. Keep the app open. A finished session
   adds 25 minutes to today's total. Start the 5-minute break when ready.
   A streak counts consecutive days with completed focus sessions.
6. Due reminders appear at startup and midnight for today and tomorrow.
   The app cannot send reminders when closed.

Data is saved in .studymate/planner.properties in the user's home folder
(on Windows, %USERPROFILE%\.studymate). Keep only one instance open.
Back up this file while the application is closed. The sample preview
uses fictional study records. The actual app starts with an empty planner.

Editing in VS Code
Open this folder. StudyMate.java contains the Swing UI and timer.
Planner.java manages records, suggestions and storage. To run edited code
use the following commands from the folder containing StudyMate.jar.

javac -d out src/studymate/Planner.java src/studymate/StudyMate.java
java -cp out studymate.StudyMate

To rebuild the launcher JAR after compiling, close StudyMate and run

jar --create --file StudyMate.jar --main-class studymate.StudyMate -C out .
