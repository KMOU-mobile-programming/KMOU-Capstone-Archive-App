package com.kmou.capstondesignarchive.Profile

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.PopupMenu
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.kmou.capstondesignarchive.R
import com.kmou.capstondesignarchive.model.Project

class WorkAdapter(
    private val items: List<Project>,
    private val onClick: (Project) -> Unit,
    private val onEdit: (Project) -> Unit,
    private val onDelete: (Project) -> Unit
) : RecyclerView.Adapter<WorkAdapter.ViewHolder>() {

    inner class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val title: TextView = view.findViewById(R.id.itemProjectTitle)
        val department: TextView = view.findViewById(R.id.itemProjectDepartment)
        val btnMore: ImageView = view.findViewById(R.id.btnMore)

        init {
            view.setOnClickListener {
                onClick(items[bindingAdapterPosition])
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val v = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_project_card, parent, false)
        return ViewHolder(v)
    }

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val p = items[position]

        holder.title.text = p.title
        holder.department.text = p.department

        holder.btnMore.setOnClickListener {
            val popup = PopupMenu(holder.itemView.context, holder.btnMore)
            popup.inflate(R.menu.menu_project_item)

            val currentUid = FirebaseAuth.getInstance().currentUser?.uid

            if (p.uploaderUid != currentUid) {
                popup.menu.findItem(R.id.menu_edit).isVisible = false
                popup.menu.findItem(R.id.menu_delete).isVisible = false
            }

            popup.setOnMenuItemClickListener { item ->
                when (item.itemId) {
                    R.id.menu_edit -> {
                        onEdit(p)
                        true
                    }
                    R.id.menu_delete -> {
                        onDelete(p)
                        true
                    }
                    else -> false
                }
            }

            popup.show()
        }
    }
}
