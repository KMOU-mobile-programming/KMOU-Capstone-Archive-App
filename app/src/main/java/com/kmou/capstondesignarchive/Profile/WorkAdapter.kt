package com.kmou.capstondesignarchive.Profile

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.kmou.capstondesignarchive.R
import com.kmou.capstondesignarchive.model.Project

class WorkAdapter(
    private val list: List<Project>,
    private val onClick: (Project) -> Unit
) : RecyclerView.Adapter<WorkAdapter.ViewHolder>() {

    inner class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val title: TextView = view.findViewById(R.id.itemProjectTitle)
        val department: TextView = view.findViewById(R.id.itemProjectDepartment)

        init {
            view.setOnClickListener {
                onClick(list[bindingAdapterPosition])
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val v = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_project_card, parent, false)
        return ViewHolder(v)
    }

    override fun getItemCount(): Int = list.size

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val p = list[position]
        holder.title.text = p.title
        holder.department.text = p.department
    }
}
