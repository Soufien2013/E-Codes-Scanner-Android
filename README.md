Project Report

E-Codes Scanner App
Pr By Soufien Amri — This is Beta Version

1. Executive Summary

This project documents the development of the E-Codes Scanner, a native Android mobile application built using Kotlin.
The application utilizes the phone's camera and ML Kit (OCR) technology to instantly read and identify food additive codes (E-Codes) from product labels.
The core functionality relies on a robust, offline-capable JSON database to provide immediate information — including risk level (High, Medium, Low) and age recommendation — to help users make informed dietary choices.

2. Introduction

This report documents the project “E-Codes Scanner,” a mobile application developed on the Android Studio platform using Kotlin.
The application aims to enable users to make conscious dietary decisions by providing a tool to scan printed food ingredient labels on certain products and instantly recognize the additive codes (E-Codes) such as E202 or E310.
Using computer vision and text recognition (OCR) technologies, the application analyzes the live camera stream in real time, detects the food codes, and then retrieves detailed information for each code from a local database that was preloaded with a list of the most common additives found in food products.
After fetching the information from the database, it displays it in an organized way, including the code type, risk level, and everything the user needs to know to determine whether the product contains substances that may cause health issues — either in the short or long term — presented clearly and easy to read.

3. Technical Stack

The project relies on the latest Android technologies to ensure performance and efficiency.

Technology	Project Role
Programming Language	Kotlin
Camera Management	    CameraX
Text Recognition	    ML Kit (Text Recognition)
Data Parsing	        GSON Library
Local Data	            Local Static JSON




4. Workflow

The application is based on a single-activity architecture (MainActivity) to provide a seamless and instant user experience.
The camera captures each frame.
ML Kit reads the text and detects E-Codes using *Regex (E\s\d{3})**.
The extracted codes are compared with the local JSON database.
The result is displayed using color indicators according to the risk level — similar to a traffic light system.

4.2 Local Data Management : The codes.json file is loaded once in the background (Dispatchers.IO) to avoid freezing the interface.



5. UI/UX Design

The interface is designed to be simple and clear.
The colors are comfortable (light green with red and orange for warnings).
A traffic-light-style color system is used to show the danger level quickly.
A flashlight button is integrated clearly for better performance in low-light conditions during scanning.



6. Conclusion and Future Development

The E-Codes Scanner represents a practical solution combining image recognition technologies with a reliable nutritional database.
It works completely offline using a local JSON database.
It provides high speed thanks to ML Kit and quick lookups using Map.

Future development plans:

Update the database remotely (e.g., Firebase Firestore).

Add manual search for codes.

Add more language support in ML Kit (Arabic and Latin) to improve scanning accuracy.





AR :

1. الملخص التنفيذي

يوثق هذا المشروع تطوير تطبيق E-Codes Scanner، وهو تطبيق أندرويد أصلي (Native Android App) تم بناؤه باستخدام Kotlin.
يستخدم التطبيق كاميرا الهاتف وتقنية ML Kit (OCR) لقراءة الأكواد الغذائية (E-Codes) من الملصقات بشكل فوري.
تعتمد الوظيفة الأساسية على قاعدة بيانات JSON محلية تعمل دون اتصال بالإنترنت (Offline)، لتوفير معلومات فورية تشمل: مستوى الخطورة (مرتفع، متوسط، منخفض) والتوصية العمرية، مما يساعد المستخدم على اتخاذ قرارات غذائية واعية.

2. المقدمة

يوثق هذا التقرير مشروع E-Codes Scanner، وهو تطبيق جوال تم تطويره على منصة Android Studio باستخدام لغة البرمجة Kotlin.
يهدف التطبيق إلى تمكين المستخدمين من اتخاذ قرارات غذائية واعية من خلال أداة تقوم بمسح المكونات الغذائية المطبوعة على المنتجات الغذائية، والتعرف الفوري على الأكواد المضافة مثل E202 أو E310.
باستخدام تقنيات Computer Vision و Text Recognition (OCR)، يقوم التطبيق بتحليل بث الكاميرا في الوقت الحقيقي، وتحديد الأكواد الغذائية، ثم يجلب المعلومات التفصيلية لكل كود من قاعدة بيانات محلية تحتوي على أكثر الأكواد الغذائية شيوعاً.
بعد استدعاء المعلومات من القاعدة، يتم عرضها بشكل منظم يوضح نوع الكود ومستوى الخطورة وكل ما يحتاجه المستخدم لمعرفة ما إذا كان المنتج يحتوي على مواد قد تسبب مشاكل صحية على المدى القصير أو الطويل، وذلك بطريقة سهلة وواضحة.

3. المكدس التقني (Technical Stack)

يعتمد المشروع على أحدث تقنيات أندرويد لضمان الأداء والكفاءة.

التقنية (Technology)	الدور في المشروع (Project Role)
لغة البرمجة	         Kotlin
إدارة الكاميرا	     CameraX
التعرف على النصوص	 ML Kit (Text Recognition)
تحليل البيانات	     GSON Library
البيانات المحلية	 Local Static JSON


4. سير العمل (Workflow)

يعتمد التطبيق على بنية النشاط الواحد (MainActivity) لتوفير تجربة استخدام سلسة وسريعة.
تقوم الكاميرا بالتقاط الإطارات بشكل مستمر.
يقرأ ML Kit النص ويكتشف رموز E-Codes باستخدام التعبير المنتظم *Regex (E\s\d{3})**.
بعد ذلك، تتم مقارنة الأكواد المستخرجة مع قاعدة بيانات JSON المحلية.
ثم تُعرض النتائج باستخدام ألوان مختلفة تشير إلى مستوى الخطورة، بطريقة تشبه نظام إشارات المرور (أحمر، برتقالي، أخضر).

4.2 إدارة البيانات المحلية (Local Data Management)

يتم تحميل ملف codes.json مرة واحدة في الخلفية باستخدام Dispatchers.IO لتجنب تجميد واجهة المستخدم أثناء التشغيل.

5. تصميم الواجهة وتجربة المستخدم (UI/UX Design)

تم تصميم واجهة المستخدم لتكون بسيطة وواضحة.
الألوان المستخدمة مريحة للعين (أخضر فاتح مع أحمر وبرتقالي للتحذير).
نظام الألوان يعتمد على مبدأ إشارات المرور لتوضيح مستوى الخطر بسرعة.
كما تم دمج زر تشغيل الفلاش (Flashlight) بشكل واضح لتمكين المسح في بيئات الإضاءة الضعيفة.

6. الخاتمة والتطوير المستقبلي (Conclusion and Future Development)

يمثل تطبيق E-Codes Scanner حلاً عملياً يجمع بين تقنيات Image Recognition و قاعدة بيانات غذائية موثوقة.
يعمل التطبيق بشكل كامل دون اتصال بالإنترنت باستخدام قاعدة بيانات JSON محلية، ويوفر سرعة عالية بفضل ML Kit وآلية البحث السريع في Map.

خطط التطوير المستقبلية تشمل:

تحديث قاعدة البيانات عن بُعد (مثل Firebase Firestore).

إضافة إمكانية البحث اليدوي عن الأكواد.

توسيع دعم اللغات في ML Kit لتشمل العربية واللاتينية لزيادة دقة المسح.