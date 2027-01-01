package com.myname.routermanager

data class RouterModelInfo(
    val brand: String,
    val modelName: String,
    val defaultIp: String,
    val defaultUser: String,
    val defaultPass: String,
    val note: String = ""
)

object RouterModelsData {
    val models = listOf(
        RouterModelInfo(
            brand = "WE (المصرية للاتصالات)",
            modelName = "ZTE H168N / H188A / F670L",
            defaultIp = "192.168.1.1",
            defaultUser = "admin",
            defaultPass = "مطبوع على ظهر الراوتر",
            note = "في أغلب موديلات WE الحديثة تكون كلمة المرور فريدة ومكتوبة أسفل الجهاز."
        ),
        RouterModelInfo(
            brand = "WE / Huawei",
            modelName = "HG630 V2 / HG633 / DG8045",
            defaultIp = "192.168.1.1",
            defaultUser = "admin",
            defaultPass = "مطبوع على ظهر الراوتر أو admin",
            note = "أحياناً يتطلب التوجيه عبر http://192.168.1.1"
        ),
        RouterModelInfo(
            brand = "Vodafone",
            modelName = "HG531 / H168N / HG658",
            defaultIp = "192.168.1.1",
            defaultUser = "vodafone أو admin",
            defaultPass = "مطبوع أسفل الراوتر",
            note = "جرب vodafone في اسم المستخدم إذا لم يعمل admin."
        ),
        RouterModelInfo(
            brand = "Orange / Etisalat",
            modelName = "Livebox / ZTE / Huawei",
            defaultIp = "192.168.1.1",
            defaultUser = "admin",
            defaultPass = "مطبوع أسفل الراوتر أو admin",
            note = "بعض الموديلات تستخدم 192.168.1.1 أو 192.168.0.1"
        ),
        RouterModelInfo(
            brand = "TP-Link",
            modelName = "Archer / TL-WR840N / TD-W8961N",
            defaultIp = "192.168.0.1",
            defaultUser = "admin",
            defaultPass = "admin (أو يطلب إنشاء باسورد جديد)",
            note = "يمكن أيضاً الدخول عبر الرابط http://tplinkwifi.net"
        ),
        RouterModelInfo(
            brand = "D-Link",
            modelName = "DIR-825 / DSL-2750U",
            defaultIp = "192.168.0.1",
            defaultUser = "admin",
            defaultPass = "admin أو فارغ",
            note = "بعض الموديلات تستخدم 192.168.1.1"
        ),
        RouterModelInfo(
            brand = "Tenda",
            modelName = "F3 / AC6 / AC10 / N301",
            defaultIp = "192.168.0.1",
            defaultUser = "لا يوجد (باسورد فقط)",
            defaultPass = "admin أو التي قمت بإنشائها",
            note = "الرابط البديل: http://tendawifi.com"
        ),
        RouterModelInfo(
            brand = "Huawei (4G/5G CPE)",
            modelName = "B310 / B315 / B535 / 5G CPE",
            defaultIp = "192.168.8.1",
            defaultUser = "admin",
            defaultPass = "admin (أو مطبوع أسفل الجهاز)",
            note = "معظم راوترات الشريحة من هواوي تستخدم 192.168.8.1"
        ),
        RouterModelInfo(
            brand = "Xiaomi",
            modelName = "Mi Router 4A / AX3000",
            defaultIp = "192.168.31.1",
            defaultUser = "لا يوجد (باسورد فقط)",
            defaultPass = "باسورد الواي فاي أو كلمة مرور مخصصة",
            note = "الرابط البديل: http://miwifi.com"
        ),
        RouterModelInfo(
            brand = "ASUS",
            modelName = "RT-AC / RT-AX Series",
            defaultIp = "192.168.1.1",
            defaultUser = "admin",
            defaultPass = "admin",
            note = "أو 192.168.50.1 أو http://router.asus.com"
        ),
        RouterModelInfo(
            brand = "Netgear",
            modelName = "Nighthawk / R6000 / DGN",
            defaultIp = "192.168.1.1",
            defaultUser = "admin",
            defaultPass = "password",
            note = "الرابط البديل: http://routerlogin.net"
        ),
        RouterModelInfo(
            brand = "MikroTik",
            modelName = "hAP / RB Series",
            defaultIp = "192.168.88.1",
            defaultUser = "admin",
            defaultPass = "فارغ (أو مطبوع على الملصق)",
            note = "يدعم الدخول عبر WebFig من المتصفح"
        )
    )
}
