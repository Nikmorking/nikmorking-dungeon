./gradlew clean jar -Dorg.gradle.java.home=/usr/lib/jvm/default-runtime
rm /home/nikmorking/.var/app/com.hypixel.HytaleLauncher/data/Hytale/UserData/Mods/ExamplePlugin-0.0.3.jar
cp /home/nikmorking/Documents/Terra/build/libs/ExamplePlugin-0.0.3.jar /home/nikmorking/.var/app/com.hypixel.HytaleLauncher/data/Hytale/UserData/Mods/
rm -r /home/nikmorking/Documents/Terra/build/libs/