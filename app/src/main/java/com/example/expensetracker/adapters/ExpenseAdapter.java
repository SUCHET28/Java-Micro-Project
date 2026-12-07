package com.example.expensetracker.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.expensetracker.R;
import com.example.expensetracker.models.Expense;
import com.example.expensetracker.utils.Constants;

import java.util.ArrayList;
import java.util.List;

/**
 * RecyclerView adapter for rendering expense items with edit and delete actions.
 */
public class ExpenseAdapter extends RecyclerView.Adapter<ExpenseAdapter.ExpenseViewHolder> {

    public interface OnExpenseActionListener {
        void onEditClick(Expense expense);

        void onDeleteClick(Expense expense);
    }

    private List<Expense> expenseList;
    private final OnExpenseActionListener listener;

    public ExpenseAdapter(List<Expense> expenseList, OnExpenseActionListener listener) {
        this.expenseList = expenseList != null ? expenseList : new ArrayList<>();
        this.listener = listener;
    }

    public void updateData(List<Expense> newExpenses) {
        this.expenseList = newExpenses != null ? newExpenses : new ArrayList<>();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ExpenseViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_expense, parent, false);
        return new ExpenseViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ExpenseViewHolder holder, int position) {
        Expense expense = expenseList.get(position);
        holder.tvCategory.setText(expense.getCategory());
        holder.tvDate.setText(expense.getExpenseDate());
        holder.tvAmount.setText(Constants.formatCurrency(expense.getAmount()));

        String desc = expense.getDescription();
        if (desc == null || desc.trim().isEmpty()) {
            holder.tvDescription.setText("No description");
        } else {
            holder.tvDescription.setText(desc);
        }

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onEditClick(expense);
            }
        });
        holder.btnEdit.setOnClickListener(v -> {
            if (listener != null) {
                listener.onEditClick(expense);
            }
        });
        holder.btnDelete.setOnClickListener(v -> {
            if (listener != null) {
                listener.onDeleteClick(expense);
            }
        });
    }

    @Override
    public int getItemCount() {
        return expenseList.size();
    }

    static class ExpenseViewHolder extends RecyclerView.ViewHolder {
        final TextView tvCategory;
        final TextView tvDate;
        final TextView tvDescription;
        final TextView tvAmount;
        final ImageButton btnEdit;
        final ImageButton btnDelete;

        ExpenseViewHolder(@NonNull View itemView) {
            super(itemView);
            tvCategory = itemView.findViewById(R.id.tvCategory);
            tvDate = itemView.findViewById(R.id.tvDate);
            tvDescription = itemView.findViewById(R.id.tvDescription);
            tvAmount = itemView.findViewById(R.id.tvAmount);
            btnEdit = itemView.findViewById(R.id.btnEdit);
            btnDelete = itemView.findViewById(R.id.btnDelete);
        }
    }
}
