# R8 rules for the release build.

# WorkManager (daily backup) creates these classes by reflection: without this R8 strips
# their constructors ("OverwritingInputMerger has no zero argument constructor").
-keep class * extends androidx.work.InputMerger { <init>(); }
-keep class * extends androidx.work.ListenableWorker {
    <init>(android.content.Context, androidx.work.WorkerParameters);
}

