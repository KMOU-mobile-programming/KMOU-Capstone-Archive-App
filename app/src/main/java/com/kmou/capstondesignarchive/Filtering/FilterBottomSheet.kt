package com.kmou.capstondesignarchive.Filtering

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.util.Log
import android.util.TypedValue
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.firebase.firestore.FirebaseFirestore
import com.kmou.capstondesignarchive.R
import java.lang.ClassCastException

class FilterBottomSheet : BottomSheetDialogFragment() {

    interface OnFilterAppliedListener {
        fun onFilterApplied(year: String?, department: String?)
    }

    private var listener: OnFilterAppliedListener? = null
    private var selectedDepartmentView: TextView? = null
    private var selectedDepartment: String? = null
    private var selectedYear: String? = null
    private lateinit var db: FirebaseFirestore

    override fun onAttach(context: Context) {
        super.onAttach(context)
        db = FirebaseFirestore.getInstance()
        try {
            listener = parentFragment as? OnFilterAppliedListener ?: context as OnFilterAppliedListener
        } catch (e: ClassCastException) {
            throw ClassCastException("$context must implement OnFilterAppliedListener")
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.bottom_sheet_filter, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val yearChipGroup = view.findViewById<ChipGroup>(R.id.year_chip_group)
        val departmentContainer = view.findViewById<ViewGroup>(R.id.department_container)
        val applyButton = view.findViewById<Button>(R.id.btn_apply_filter)
        val resetButton = view.findViewById<Button>(R.id.btn_reset_filter)

        // 초기 선택값 설정
        val initialYear = arguments?.getString("selectedYear")
        val initialDepartment = arguments?.getString("selectedDepartment")

        if (initialYear != null) {
            for (i in 0 until yearChipGroup.childCount) {
                val chip = yearChipGroup.getChildAt(i) as Chip
                if (chip.text.toString() == initialYear) {
                    chip.isChecked = true
                    break
                }
            }
        } else {
             yearChipGroup.clearCheck()
        }
        
        loadDepartments(departmentContainer, initialDepartment)

        applyButton.setOnClickListener {
            val selectedYearId = yearChipGroup.checkedChipId
            selectedYear = if (selectedYearId != View.NO_ID) {
                view.findViewById<Chip>(selectedYearId).text.toString()
            } else {
                null
            }

            listener?.onFilterApplied(selectedYear, selectedDepartment)
            dismiss()
        }

        resetButton.setOnClickListener {
            yearChipGroup.clearCheck()
            selectedDepartmentView?.let {
                it.background = null
                it.setTypeface(null, Typeface.NORMAL)
                it.setTextColor(ContextCompat.getColor(requireContext(), android.R.color.black))
                val outValue = TypedValue()
                if (requireContext().theme.resolveAttribute(android.R.attr.selectableItemBackground, outValue, true)) {
                    it.setBackgroundResource(outValue.resourceId)
                }
            }
            selectedDepartmentView = null
            selectedDepartment = null
            selectedYear = null
            listener?.onFilterApplied(null, null)
            dismiss()
        }
    }

    private fun loadDepartments(container: ViewGroup, initialDepartment: String?) {
        db.collection("projects").get().addOnSuccessListener { documents ->
            if (isAdded) { // Ensure fragment is still attached
                val departments = documents.mapNotNull { it.getString("department") }.toSet().sorted()
                container.removeAllViews()

                val outValue = TypedValue()
                val backgroundResId = if (requireContext().theme.resolveAttribute(android.R.attr.selectableItemBackground, outValue, true)) {
                    outValue.resourceId
                } else {
                    0 // fallback
                }

                departments.forEach { departmentName ->
                    val textView = TextView(requireContext()).apply {
                        text = departmentName
                        textSize = 16f
                        val padding = (12 * resources.displayMetrics.density).toInt()
                        setPadding(padding, padding, padding, padding)
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT
                        )
                        if (backgroundResId != 0) {
                            setBackgroundResource(backgroundResId)
                        }
                        isClickable = true
                        isFocusable = true
                        setTextColor(ContextCompat.getColor(requireContext(), android.R.color.black))
                        setOnClickListener { selectDepartment(this) }
                    }
                    container.addView(textView)
                    if (departmentName == initialDepartment) {
                        selectDepartment(textView)
                    }
                }
            }
        }.addOnFailureListener { exception ->
            Log.w(TAG, "Error getting departments: ", exception)
        }
    }

     private fun selectDepartment(departmentView: TextView) {
        // 이전에 선택된 뷰 스타일 리셋
        selectedDepartmentView?.let {
            it.setTypeface(null, Typeface.NORMAL)
            it.setTextColor(ContextCompat.getColor(requireContext(), android.R.color.black))
            val outValue = TypedValue()
            if (requireContext().theme.resolveAttribute(android.R.attr.selectableItemBackground, outValue, true)) {
                it.setBackgroundResource(outValue.resourceId)
            }
        }

        // 새로 선택된 뷰 스타일 적용
        departmentView.setBackgroundResource(R.drawable.bg_department_selected)
        departmentView.setTypeface(null, Typeface.BOLD)
        departmentView.setTextColor(Color.WHITE)


        selectedDepartmentView = departmentView
        selectedDepartment = departmentView.text.toString()
    }


    companion object {
        const val TAG = "FilterBottomSheet"
        fun newInstance(year: String?, department: String?): FilterBottomSheet {
            val fragment = FilterBottomSheet()
            val args = Bundle()
            args.putString("selectedYear", year)
            args.putString("selectedDepartment", department)
            fragment.arguments = args
            return fragment
        }
    }
}
