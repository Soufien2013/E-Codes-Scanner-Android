package com.example.checkecodes

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaPlayer // AR: مكتبة تشغيل وإدارة ملفات الصوت.
import android.net.Uri
import android.os.Bundle
import android.text.Html
import android.util.Log
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.* // EN: Core libraries for camera handling (CameraX).
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import com.example.checkecodes.databinding.ActivityMainBinding
import com.google.gson.Gson // EN: Library for converting JSON strings to Kotlin objects.
import com.google.gson.reflect.TypeToken
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition // EN: ML Kit Text Recognition client.
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.io.IOException
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.regex.Pattern

/**
 * AR: الفئة الرئيسية التي تدير واجهة التطبيق، وتشغيل الكاميرا، والتعرف على النص (ML Kit)، والبحث في قاعدة البيانات المحلية (JSON).
 * EN: The main Activity responsible for UI management, CameraX integration, ML Kit text analysis, and local data lookup.
 */
class MainActivity : AppCompatActivity() {

    // ===================================================
    // ⬇️ كلاس البيانات: ECode (Data Class)
    // ===================================================
    /**
     * AR: نموذج البيانات (Data Model) الذي يمثل هيكل كل مادة مُضافة (E-Code) في ملف codes.json.
     * EN: Data class representing the structure of a single E-Code entry in the local JSON database.
     */
    data class ECode(
        val code: String,
        val name: String,
        val type: String,
        val risk: String,
        val recommended_age: String,
        val description: String,
        val is_healthy: String = "" // EN: Optional field for future use.
    )

    private lateinit var binding: ActivityMainBinding // EN: View binding for accessing UI elements easily.
    private lateinit var cameraExecutor: ExecutorService // EN: Dedicated thread pool for heavy camera operations (ML Kit processing).
    private lateinit var imageCapture: ImageCapture // EN: CameraX use case for capturing still images for analysis.
    private lateinit var allECodes: List<ECode> // AR: قائمة لتخزين جميع الأكواد المُضافة التي تم تحميلها من JSON.
    private var mediaPlayer: MediaPlayer? = null // AR: متغير لإدارة ملف الصوت الترحيبي.

    // 🆕 AR: متغيرات التحكم في الكاميرا والفلاش
    private var camera: Camera? = null // EN: Reference to the active camera instance for torch control.
    private var isFlashOn: Boolean = false // EN: Current state of the flashlight (torch).

    /**
     * AR: مُسجِّل نتائج طلب الأذونات. يستخدم الطريقة الحديثة (Activity Result API) لطلب صلاحية الكاميرا.
     * EN: Registers the callback for permission request results (Camera).
     */
    private val activityResultLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
            if (isGranted) {
                // AR: إذا مُنحت الصلاحية، انتقل إلى شاشة الكاميرا وابدأ التشغيل.
                showCameraScreen()
                startCamera()
            } else {
                // EN: Show a persistent message if permission is denied.
                Toast.makeText(this, "صلاحية الكاميرا مطلوبة لبدء التطبيق.", Toast.LENGTH_LONG).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // EN: Initialize the executor with a single background thread.
        cameraExecutor = Executors.newSingleThreadExecutor()

        // AR: 1. قراءة قاعدة بيانات JSON وتحميلها بشكل متزامن عند بدء التطبيق.
        allECodes = loadECodes(this)
        if (allECodes.isEmpty()) {
            // EN: Critical error handling if data loading fails.
            Toast.makeText(this, "خطأ: فشل تحميل قاعدة بيانات الأكواد.", Toast.LENGTH_LONG).show()
        }

        // AR: 2. إعداد واجهة الترحيب وتشغيل الصوت الترحيبي.
        setupWelcomeScreen()

        // 3. إعداد الأزرار في شاشة الكاميرا (Scan and Clear).
        binding.btnCapture.setOnClickListener {
            capturePhoto()
        }
        binding.btnClear.setOnClickListener {
            resetView() // EN: Resets the text status and result area.
        }
    }

    // ________________________________
    //  (UI Functions)
    // _________________________________

    /**
     * AR: تهيئة شاشة الترحيب وتشغيل ملف الصوت المسجل (welcome_audio.mp3).
     * EN: Sets up the welcome screen and initiates MediaPlayer for the welcome audio playback.
     */
    private fun setupWelcomeScreen() {
        binding.welcomeContainer.visibility = View.VISIBLE // AR: إظهار حاوية الترحيب.
        binding.cameraContainer.visibility = View.GONE // EN: Hide the camera view initially.

        // 🆕 1. تهيئة MediaPlayer وتشغيل الصوت المسجل (مرة واحدة فقط)
        try {
            // EN: MediaPlayer created from the raw resource file.
            mediaPlayer = MediaPlayer.create(this, R.raw.welcome_audio)

            if (mediaPlayer != null) {
                mediaPlayer?.start() // EN: Starts the audio playback.
                Log.i("MediaPlayer", "تشغيل الصوت المسجل بنجاح (مرة واحدة).")
            } else {
                Log.e("MediaPlayer", "فشل إنشاء MediaPlayer، تأكد من وجود الملف في res/raw/welcome_audio.mp3")
            }
        } catch (e: Exception) {
            Log.e("MediaPlayer", "خطأ أثناء تشغيل الصوت: ${e.message}")
        }

        binding.btnStart.setOnClickListener {
            // 🆕 2. إيقاف وتحرير MediaPlayer قبل الانتقال إلى شاشة الكاميرا لتجنب تسرب الموارد.
            mediaPlayer?.stop()
            mediaPlayer?.release() // EN: Crucial step to free up system resources.
            mediaPlayer = null

            requestPermissionsAndStart()
        }

        // AR: إعداد روابط التواصل الاجتماعي للمطور.
        setupSocialMediaLinks()
    }

    /**
     * EN: Switches the view from the welcome container to the live camera view.
     */
    private fun showCameraScreen() {
        binding.welcomeContainer.visibility = View.GONE
        binding.cameraContainer.visibility = View.VISIBLE
        resetView()
    }

    /**
     * AR: التحقق من صلاحية الكاميرا. إذا مُنحت، يبدأ تشغيل الكاميرا، وإلا يطلب الصلاحية من المستخدم.
     * EN: Checks and requests the CAMERA permission using the modern Activity Result Launcher.
     */
    private fun requestPermissionsAndStart() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            showCameraScreen()
            startCamera()
        } else {
            activityResultLauncher.launch(Manifest.permission.CAMERA) // EN: Triggers the permission request dialog.
        }
    }

    /**
     * AR: ربط أيقونات المطور بوظيفة فتح الروابط الخارجية.
     * EN: Sets up click listeners for developer social media icons.
     */
    private fun setupSocialMediaLinks() {
        binding.iconFacebook.setOnClickListener { openUrl("https://www.facebook.com/stinx.xi") }
        binding.iconGithub.setOnClickListener { openUrl("https://github.com/Soufien2013") }
        binding.iconLinkedin.setOnClickListener { openUrl("https://www.linkedin.com/in/soufien013/") }
    }

    /**
     * EN: General function to handle opening a URL safely in an external browser.
     */
    private fun openUrl(url: String) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(this, "تعذر فتح الرابط.", Toast.LENGTH_SHORT).show()
            Log.e("MainActivity", "Error opening URL: $url", e)
        }
    }

    // ===================================================
    // وظائف المنطق (Core Logic)
    // ===================================================

    /**
     * AR: دالة حاسمة لتحميل وتحليل قاعدة بيانات الأكواد (codes.json) من مجلد الأصول (assets).
     * EN: Loads and parses the JSON database from the 'assets' folder into a list of ECode objects.
     */
    private fun loadECodes(context: Context): List<ECode> {
        return try {
            // EN: Opens the JSON file and reads its content into a single string.
            val jsonString = context.assets.open("codes.json")
                .bufferedReader()
                .use { it.readText() }

            // EN: Uses Gson to deserialize the JSON array into a List<ECode>.
            val listType = object : TypeToken<List<ECode>>() {}.type
            Gson().fromJson(jsonString, listType)
        } catch (ioException: IOException) {
            Log.e("MainActivity", "Error loading codes.json", ioException)
            ioException.printStackTrace()
            // AR: في حالة الفشل، تعود بقائمة فارغة لضمان عدم تعطل التطبيق.
            emptyList()
        }
    }

    /**
     * AR: دالة إعداد وربط الكاميرا عبر CameraX. تحدد استخدامات العرض المباشر (Preview) والتقاط الصور (ImageCapture).
     * EN: Initializes CameraX, sets up the Preview and ImageCapture use cases, and binds them to the Activity lifecycle.
     */
    private fun startCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)
        cameraProviderFuture.addListener({
            val cameraProvider: ProcessCameraProvider = cameraProviderFuture.get()
            // EN: Preview use case configuration.
            val preview = Preview.Builder().build().also {
                it.setSurfaceProvider(binding.previewView.surfaceProvider)
            }
            // EN: ImageCapture use case configured for minimal latency.
            imageCapture = ImageCapture.Builder()
                .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                .build()
            val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA // EN: Ensures the back camera is used.
            try {
                // AR: إلغاء ربط أي حالات استخدام سابقة ثم ربط الحالات الجديدة.
                cameraProvider.unbindAll()

                // 🆕 AR: ربط الحالات الجديدة والحصول على مرجع الكاميرا للتحكم في الفلاش.
                camera = cameraProvider.bindToLifecycle(this, cameraSelector, preview, imageCapture)

                // 🆕 AR: إعداد زر الفلاش الآن بعد ربط الكاميرا بنجاح.
                setupFlashToggle()

            } catch (exc: Exception) {
                // EN: Handles exceptions during camera binding (e.g., if camera is already in use).
                Log.e("MainActivity", "Use case binding failed", exc)
                Toast.makeText(this, "فشل ربط الكاميرا.", Toast.LENGTH_SHORT).show()
            }
        }, ContextCompat.getMainExecutor(this))
    }

    /**
     * AR: إعداد زر الفلاش والمنطق الخاص بتشغيل/إيقاف مصباح الكاميرا (Torch).
     * EN: Sets up the flash toggle button and the logic for controlling the camera torch (flashlight).
     */
    private fun setupFlashToggle() {
        // AR: التحقق مما إذا كانت الكاميرا الحالية تدعم الفلاش (المصباح).
        val flashUnit = camera?.cameraInfo?.hasFlashUnit() ?: false

        if (flashUnit) {
            // AR: الكاميرا تدعم الفلاش، لذا اجعل الزر مرئياً.
            binding.btnFlashToggle.visibility = View.VISIBLE

            // AR: مراقبة حالة المصباح (TorchState) لتحديث حالة isFlashOn وأيقونة الزر.
            // هذا يضمن تحديث الأيقونة حتى لو تم إطفاء الفلاش بواسطة التطبيق.
            camera?.cameraInfo?.torchState?.observe(this) { torchState ->
                if (torchState != null) {
                    isFlashOn = torchState == TorchState.ON
                    // AR: تحديث الأيقونة بناءً على حالة الفلاش الحالية.
                    val iconRes = if (isFlashOn) R.drawable.ic_flash_on_24 else R.drawable.ic_flash_off_24
                    binding.btnFlashToggle.setImageResource(iconRes)
                }
            }

            // AR: عند النقر، قم بتبديل حالة المصباح.
            binding.btnFlashToggle.setOnClickListener {
                // AR: استخدام enableTorch لتبديل الحالة (تشغيل إذا كان مطفأ، إطفاء إذا كان مشغلاً).
                camera?.cameraControl?.enableTorch(!isFlashOn)
            }
        } else {
            // AR: الكاميرا لا تدعم الفلاش، إخفاء الزر لعدم الحاجة إليه.
            binding.btnFlashToggle.visibility = View.GONE
        }
    }


    /**
    AR: تلتقط صورة ثابتة من الكاميرا وتجهزها لعملية التعرف على النص.
     * EN: Captures a photo using the ImageCapture use case and prepares the ImageProxy for ML Kit.
     */

    private fun capturePhoto() {
        if (!::imageCapture.isInitialized) {
            Toast.makeText(this, "الكاميرا غير جاهزة بعد.", Toast.LENGTH_SHORT).show()
            return
        }
        binding.tvStatus.text = "جاري التقاط الصورة وتحليل النص... 📸" // EN: Update status for user feedback.

        imageCapture.takePicture(
            ContextCompat.getMainExecutor(this),
            object : ImageCapture.OnImageCapturedCallback() {
                override fun onCaptureSuccess(imageProxy: ImageProxy) {
                    val mediaImage = imageProxy.image
                    if (mediaImage != null) {
                        // EN: Converts the camera image into an ML Kit InputImage object.
                        val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
                        analyzeImageText(image) // AR: استدعاء دالة تحليل النص.
                    }
                    imageProxy.close() // EN: Crucial step to release the ImageProxy resource.
                }

                override fun onError(exception: ImageCaptureException) {
                    // EN: Error handling for capture failure.
                    Toast.makeText(this@MainActivity, "فشل التقاط الصورة: ${exception.message}", Toast.LENGTH_SHORT).show()
                    binding.tvStatus.text = "❌ فشل التقاط الصورة. حاول مرة أخرى."
                }
            }
        )
    }

    /**
     * AR: تستخدم ML Kit Text Recognizer لتحليل النص اللاتيني في الصورة المدخلة.
     * EN: Processes the input image using ML Kit's Latin Text Recognizer.
     */
    private fun analyzeImageText(image: InputImage) {
        // EN: Gets the default Text Recognition client instance.
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        recognizer.process(image)
            .addOnSuccessListener { visionText ->
                // AR: في حال النجاح، يستخرج النص الكلي ويبدأ البحث عن أكواد E-Codes.
                binding.tvStatus.text = "تم تحليل النص بنجاح. جاري البحث عن الأكواد... 🔎"
                findAndDisplayECodes(visionText.text)
            }
            .addOnFailureListener { e ->
                // EN: Handles failure during the text recognition process.
                binding.tvStatus.text = "⚠️ فشل التعرف على النص. قد تكون الإضاءة سيئة."
                binding.tvResult.text = "خطأ في التعرف على النص: ${e.localizedMessage}"
            }
    }

    /**
     * AR: دالة المنطق الأساسية: تبحث عن نمط E-Code باستخدام RegEx، ثم تطابقه مع قاعدة البيانات المحلية لعرض النتائج.
     * EN: Core logic function. Uses Regular Expressions to find potential E-Codes in the text and matches them against the loaded database.
     */
    private fun findAndDisplayECodes(fullText: String) {
        val results = StringBuilder()
        // EN: Regular Expression pattern to find E followed by 3 digits (with optional letter and spaces/hyphens).
        val eCodePattern = Pattern.compile("E\\s*[-]?\\s*\\d{3}[a-z]?", Pattern.CASE_INSENSITIVE)
        val matcher = eCodePattern.matcher(fullText)
        val foundCodes = mutableSetOf<String>() // EN: Use a Set to avoid duplicates.

        while (matcher.find()) {
            // AR: تنظيف الكود (إزالة المسافات والواصلات) قبل البحث في قاعدة البيانات.
            val rawCode = matcher.group().uppercase().replace(" ", "").replace("-", "")
            foundCodes.add(rawCode)
        }

        if (foundCodes.isEmpty()) {
            // EN: Display message if no codes were detected by the pattern.
            results.append("لم يتم العثور على أي E-codes واضحة في الصورة.<br/><br/>")
            results.append("يرجى التأكد من أن المكونات مرئية وواضحة تحت إضاءة جيدة.")
            // AR: استخدام Html.fromHtml لعرض رسائل تحتوي على تنسيق HTML.
            @Suppress("DEPRECATION")
            binding.tvResult.text = Html.fromHtml(results.toString(), Html.FROM_HTML_MODE_LEGACY)
        } else {
            results.append("✅ **تم العثور على الأكواد التالية في المكونات:**<br/><br/>")

            foundCodes.forEach { code ->
                // EN: Search the local database for the found code.
                val foundECode = allECodes.find { it.code.uppercase() == code }

                if (foundECode != null) {
                    // AR: تحديد رمز الخطر المناسب بناءً على قيمة حقل 'risk'.
                    val riskEmoji = when (foundECode.risk.trim()) {
                        "مرتفع" -> "🚨"
                        "متوسط" -> "🔶"
                        else -> "🟢"
                    }

                    // EN: HTML formatting for center alignment and coloring.
                    results.append("<center>")
                    results.append("--------------------------------------<br/>")
                    results.append("$riskEmoji <font color=\"#000000\"> كــود المـادة المضـافة</font><br/>")

                    // 🔄 AR: استخدام تنسيق HTML مُعقد لعرض تفاصيل الكود بألوان وخطوط غامقة لزيادة الوضوح.
                    results.append("<font color=\"#4CAF50\"> &nbsp; &nbsp; • <b>الكود:</b></font> <font color=\"#000000\"><b>${foundECode.code}</b></font><br/>")
                    results.append("<font color=\"#4CAF50\"> &nbsp; &nbsp; • <b>الاسم:</b></font> <font color=\"#000000\"><b>${foundECode.name}</b></font><br/>")
                    results.append("<font color=\"#4CAF50\"> &nbsp; &nbsp; • <b>النوع:</b></font> <font color=\"#000000\"><b>${foundECode.type}</b></font><br/>")
                    results.append("<font color=\"#4CAF50\"> &nbsp; &nbsp; • <b>الخطورة:</b></font> <font color=\"#000000\"><b>${foundECode.risk}</b></font><br/>")
                    results.append("<font color=\"#4CAF50\"> &nbsp; &nbsp; • <b>العمر الموصى به:</b></font> <font color=\"#000000\"><b>${foundECode.recommended_age}</b></font><br/>")
                    results.append("<font color=\"#4CAF50\"> &nbsp; &nbsp; • <b>الوصف:</b></font> <font color=\"#000000\"><b>${foundECode.description}</b></font><br/>")
                    results.append("--------------------------------------<br/>")
                    results.append("</center>")

                } else {
                    // EN: Display if an E-code pattern was found but not present in the local database.
                    results.append("<center>")
                    results.append("--------------------------------------<br/>")
                    results.append("❓ <font color=\"#000000\">**الكود:**</font> <font color=\"#000000\"><b>${code}</b></font> - غير موجود في قاعدة البيانات المحلية.<br/>")
                    results.append("--------------------------------------<br/>")
                    results.append("</center>")
                }
            }
            binding.tvStatus.text = "✅ تم العثور على ${foundCodes.size} كود. يرجى مراجعة النتائج."
            // AR: استخدام Html.fromHtml لتفسير التنسيقات والألوان وعرض النتائج في واجهة المستخدم.
            @Suppress("DEPRECATION")
            binding.tvResult.text = Html.fromHtml(results.toString(), Html.FROM_HTML_MODE_LEGACY)
        }
    }

    /**
     * EN: Resets the camera screen status and result text to initial values.
     */
    private fun resetView() {
        binding.tvStatus.text = "وجه الكاميرا نحو مكونات المنتج واضغط على Scan E-Code"
        binding.tvResult.text = "النتائج ستظهر هنا بعد المسح..."
    }

    /**
     * AR: دالة حاسمة (Lifecycle Method). يجب استدعاؤها لتحرير الموارد الثقيلة (مثل MediaPlayer و CameraExecutor) عند تدمير النشاط.
     * EN: Overrides onDestroy() to ensure MediaPlayer and cameraExecutor resources are properly released, preventing memory leaks and resource conflicts.
     */
    override fun onDestroy() {
        // EN: Release MediaPlayer if it was initialized.
        mediaPlayer?.stop()
        mediaPlayer?.release()
        mediaPlayer = null

        // 🆕 AR: إيقاف المصباح (Torch) إذا كان قيد التشغيل عند مغادرة النشاط.
        camera?.cameraControl?.enableTorch(false)
        camera = null

        super.onDestroy()
        cameraExecutor.shutdown() // EN: Shut down the background thread pool used for camera analysis.
    }
}