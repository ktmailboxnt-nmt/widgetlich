package vn.widgetlich.lunar

/** Một sao trong Nhị thập bát tú. */
data class Mansion(val short: String, val fullName: String, val isGood: Boolean)

/** Nhị thập bát tú: 28 sao luân phiên theo ngày. */
object Stars28 {
    val ALL = listOf(
        Mansion("Giác", "Giác Mộc Giao", true),
        Mansion("Cang", "Cang Kim Long", false),
        Mansion("Đê", "Đê Thổ Lạc", false),
        Mansion("Phòng", "Phòng Nhật Thố", true),
        Mansion("Tâm", "Tâm Nguyệt Hồ", false),
        Mansion("Vĩ", "Vĩ Hỏa Hổ", true),
        Mansion("Cơ", "Cơ Thủy Báo", true),
        Mansion("Đẩu", "Đẩu Mộc Giải", true),
        Mansion("Ngưu", "Ngưu Kim Ngưu", false),
        Mansion("Nữ", "Nữ Thổ Bức", false),
        Mansion("Hư", "Hư Nhật Thử", false),
        Mansion("Nguy", "Nguy Nguyệt Yến", false),
        Mansion("Thất", "Thất Hỏa Trư", true),
        Mansion("Bích", "Bích Thủy Du", true),
        Mansion("Khuê", "Khuê Mộc Lang", false),
        Mansion("Lâu", "Lâu Kim Cẩu", true),
        Mansion("Vị", "Vị Thổ Trĩ", true),
        Mansion("Mão", "Mão Nhật Kê", false),
        Mansion("Tất", "Tất Nguyệt Ô", true),
        Mansion("Chủy", "Chủy Hỏa Hầu", false),
        Mansion("Sâm", "Sâm Thủy Viên", true),
        Mansion("Tỉnh", "Tỉnh Mộc Hãn", true),
        Mansion("Quỷ", "Quỷ Kim Dương", false),
        Mansion("Liễu", "Liễu Thổ Chương", false),
        Mansion("Tinh", "Tinh Nhật Mã", false),
        Mansion("Trương", "Trương Nguyệt Lộc", true),
        Mansion("Dực", "Dực Hỏa Xà", false),
        Mansion("Chẩn", "Chẩn Thủy Dẫn", true),
    )

    fun of(jd: Int): Mansion = ALL[(jd + 11) % 28]
}
