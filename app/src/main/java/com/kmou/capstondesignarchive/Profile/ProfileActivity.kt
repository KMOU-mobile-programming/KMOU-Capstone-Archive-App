package com.kmou.capstondesignarchive.Profile

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.util.Base64
import android.util.TypedValue
import android.widget.Button
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.PopupMenu
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.bumptech.glide.Glide
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import com.kmou.capstondesignarchive.Bookmark.BookmarkActivity
import com.kmou.capstondesignarchive.Home.HomeActivity
import com.kmou.capstondesignarchive.LoginActivity
import com.kmou.capstondesignarchive.R
import com.kmou.capstondesignarchive.Upload.UploadActivity
import java.io.ByteArrayOutputStream

class ProfileActivity : AppCompatActivity() {

    private lateinit var btnWork: Button
    private lateinit var btnInfo: Button
    private lateinit var btnSettings: ImageButton
    private lateinit var btnMore: ImageButton
    private lateinit var tvProfileName: TextView
    private lateinit var imgProfile: ImageView
    private lateinit var bottomNav: BottomNavigationView
    private lateinit var fabUpload: FloatingActionButton

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseDatabase.getInstance().reference
    private val uid: String?
        get() = auth.currentUser?.uid

    private var currentTabIndex = 1 // 0: Work, 1: Info

    private val galleryLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let { compressAndUploadProfileImage(it) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_profile)

        // 🔥 로그인 검증
        if (uid == null) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        // UI 초기화
        btnWork = findViewById(R.id.btnWork)
        btnInfo = findViewById(R.id.btnInfo)
        btnSettings = findViewById(R.id.btnSettings)
        btnMore = findViewById(R.id.btnMore)
        tvProfileName = findViewById(R.id.tvProfileName)
        imgProfile = findViewById(R.id.imgProfile)
        bottomNav = findViewById(R.id.bottom_navigation)
        fabUpload = findViewById(R.id.fab_upload)

        setupBottomNavigation()
        loadProfile(uid!!)

        // 기본 탭 = Info
        selectTab(btnInfo)
        supportFragmentManager.beginTransaction()
            .replace(R.id.profileFragmentContainer, ProfileInfoFragment.newInstance(uid!!))
            .commit()
        currentTabIndex = 1


        // 탭 클릭 이벤트
        btnWork.setOnClickListener {
            if (currentTabIndex != 0) {
                selectTab(btnWork)
                replaceFragment(ProfileWorkFragment(), 0)
            }
        }

        btnInfo.setOnClickListener {
            if (currentTabIndex != 1) {
                selectTab(btnInfo)
                replaceFragment(ProfileInfoFragment.newInstance(uid!!), 1)
            }
        }

        // 설정 버튼 클릭 이벤트
        btnSettings.setOnClickListener { 
            val popup = PopupMenu(this, it)
            popup.menuInflater.inflate(R.menu.settings_menu, popup.menu)
            popup.setOnMenuItemClickListener { item ->
                when (item.itemId) {
                    R.id.menu_info -> {
                        showDeveloperInfoDialog()
                        true
                    }
                    R.id.menu_logout -> {
                        auth.signOut()
                        val intent = Intent(this, LoginActivity::class.java)
                        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                        startActivity(intent)
                        finish()
                        true
                    }
                    else -> false
                }
            }
            popup.show()
        }

        // 더보기 버튼 클릭 이벤트
        btnMore.setOnClickListener { 
            val popup = PopupMenu(this, it)
            popup.menuInflater.inflate(R.menu.more_menu, popup.menu)
            popup.setOnMenuItemClickListener { item ->
                when (item.itemId) {
                    R.id.menu_edit_profile_picture -> {
                        galleryLauncher.launch("image/*")
                        true
                    }
                    else -> false
                }
            }
            popup.show()
        }

        fabUpload.setOnClickListener {
            val intent = Intent(this, UploadActivity::class.java)
            intent.putExtra("uid", uid)
            startActivity(intent)
        }
    }

    override fun onResume() {
        super.onResume()
        bottomNav.selectedItemId = R.id.nav_profile
    }
    
    private fun showDeveloperInfoDialog() {
        val developerInfo = """
        이름: 강경빈
이메일: kkb@kmou.ac.kr

        이름: 박채민
이메일: pcm@kmou.ac.kr

        이름: 강민수
이메일: kms@kmou.ac.kr

        Capstone Design 2024
        """.trimIndent()

        AlertDialog.Builder(this)
            .setTitle("개발자 정보")
            .setMessage(developerInfo)
            .setPositiveButton("확인", null)
            .show()
    }

    private fun setupBottomNavigation() {
        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> {
                    startActivity(Intent(this, HomeActivity::class.java))
                    finish()
                    true
                }
                R.id.nav_search -> {
                    startActivity(Intent(this, com.kmou.capstondesignarchive.Search.SearchActivity::class.java))
                    true
                }
                R.id.nav_upload -> {
                    if (uid != null) {
                        val intent = Intent(this, UploadActivity::class.java)
                        intent.putExtra("uid", uid)
                        startActivity(intent)
                    } else {
                        Toast.makeText(this, "로그인이 필요합니다.", Toast.LENGTH_SHORT).show()
                        startActivity(Intent(this, LoginActivity::class.java))
                    }
                    true
                }
                R.id.nav_bookmark -> {
                    if (uid != null) {
                        startActivity(Intent(this, BookmarkActivity::class.java))
                        finish()
                    } else {
                        startActivity(Intent(this, LoginActivity::class.java))
                    }
                    true
                }
                R.id.nav_profile -> {
                    true
                }
                else -> false
            }
        }
    }

    private fun loadProfile(uid: String) {
        db.child("users").child(uid).get()
            .addOnSuccessListener { snapshot ->
                if (snapshot.exists()) {
                    val name = snapshot.child("name").value?.toString() ?: "이름 없음"
                    val profileImgBase64 = snapshot.child("userProfile").value?.toString()

                    tvProfileName.text = name
                    if (!profileImgBase64.isNullOrEmpty()) {
                        val decodedBytes = Base64.decode(profileImgBase64, Base64.DEFAULT)
                        Glide.with(this).load(decodedBytes).circleCrop().into(imgProfile)
                    }
                }
            }
    }

    private fun compressAndUploadProfileImage(uri: Uri) {
        try {
            val inputStream = contentResolver.openInputStream(uri)
            val bitmap = BitmapFactory.decodeStream(inputStream)
            val baos = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, 50, baos)
            val byteArray = baos.toByteArray()
            val base64Image = Base64.encodeToString(byteArray, Base64.DEFAULT)

            db.child("users").child(uid!!).child("userProfile").setValue(base64Image)
                .addOnSuccessListener {
                    Toast.makeText(this, "프로필 사진이 변경되었습니다.", Toast.LENGTH_SHORT).show()
                    val decodedBytes = Base64.decode(base64Image, Base64.DEFAULT)
                    Glide.with(this).load(decodedBytes).circleCrop().into(imgProfile)
                }
                .addOnFailureListener { 
                    Toast.makeText(this, "DB 업로드에 실패했습니다.", Toast.LENGTH_SHORT).show()
                }

        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "사진 처리에 실패했습니다.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun replaceFragment(fragment: Fragment, newIndex: Int) {
        val transaction = supportFragmentManager.beginTransaction()
        val oldIndex = currentTabIndex

        if (newIndex > oldIndex) {
            transaction.setCustomAnimations(R.anim.slide_in_right, R.anim.slide_out_left)
        } else {
            transaction.setCustomAnimations(R.anim.slide_in_left, R.anim.slide_out_right)
        }
        
        transaction.replace(R.id.profileFragmentContainer, fragment).commit()
        currentTabIndex = newIndex
    }

    private fun selectTab(selected: Button) {
        val selectedBg = ContextCompat.getDrawable(this, R.drawable.tab_selected_bg)
        val unselectedBg = ContextCompat.getDrawable(this, R.drawable.tab_unselected_bg)
        
        val typedValue = TypedValue()
        theme.resolveAttribute(com.google.android.material.R.attr.colorOnPrimary, typedValue, true)
        val colorOnPrimary = typedValue.data
        theme.resolveAttribute(com.google.android.material.R.attr.colorOnSurface, typedValue, true)
        val colorOnSurface = typedValue.data

        val buttons = listOf(btnWork, btnInfo)
        buttons.forEach { btn ->
            btn.background = if (btn == selected) selectedBg else unselectedBg
            btn.setTextColor(if (btn == selected) colorOnPrimary else colorOnSurface)
        }
    }
}