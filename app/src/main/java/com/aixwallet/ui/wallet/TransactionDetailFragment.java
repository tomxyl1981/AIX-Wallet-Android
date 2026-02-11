package com.aixwallet.ui.wallet;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Typeface;
import android.os.AsyncTask;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.aixwallet.R;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public class TransactionDetailFragment extends Fragment {

    private static final String ARG_TXID = "txid";
    private static final String TRANSACTION_API_URL = "http://www.aixexplorer.tech/api/transaction?txid=%s&verbose=1";

    private LinearLayout layoutDetails;
    private TextView tvTitle;
    private OkHttpClient httpClient = new OkHttpClient();
    private SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());

    public static TransactionDetailFragment newInstance(String txid) {
        TransactionDetailFragment fragment = new TransactionDetailFragment();
        Bundle args = new Bundle();
        args.putString(ARG_TXID, txid);
        fragment.setArguments(args);
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_transaction_detail, container, false);

        layoutDetails = view.findViewById(R.id.layout_details);
        tvTitle = view.findViewById(R.id.tv_title);

        Button btnBack = view.findViewById(R.id.back_button);
        btnBack.setOnClickListener(v -> {
            if (getParentFragmentManager().getBackStackEntryCount() > 0) {
                getParentFragmentManager().popBackStack();
            }
        });

        if (getArguments() != null) {
            String txid = getArguments().getString(ARG_TXID);
            tvTitle.setText("Transaction: " + txid.substring(0, Math.min(12, txid.length())) + "...");
            loadTransactionDetail(txid);
        }

        return view;
    }

    private void loadTransactionDetail(String txid) {
        new LoadTransactionTask().execute(txid);
    }

    private class LoadTransactionTask extends AsyncTask<String, Void, String> {
        @Override
        protected String doInBackground(String... txids) {
            String txid = txids[0];
            String url = String.format(TRANSACTION_API_URL, txid);

            try {
                Request request = new Request.Builder()
                        .url(url)
                        .build();

                Response response = httpClient.newCall(request).execute();
                if (response.isSuccessful() && response.body() != null) {
                    return response.body().string();
                }
            } catch (IOException e) {
                return "Error: " + e.getMessage();
            }
            return "Error: Failed to fetch transaction";
        }

        @Override
        protected void onPostExecute(String result) {
            if (getActivity() == null) return;

            if (result.startsWith("Error")) {
                addErrorText(result);
                return;
            }

            try {
                JSONObject tx = new JSONObject(result);
                displayTransactionDetail(tx);
            } catch (Exception e) {
                addErrorText("Error parsing transaction: " + e.getMessage());
            }
        }
    }

    private void displayTransactionDetail(JSONObject tx) {
        try {
            JSONObject status = tx.optJSONObject("status");
            boolean confirmed = status != null && status.optBoolean("confirmed", false);
            long height = status != null ? status.optLong("height", 0) : 0;

            JSONObject txn = tx.optJSONObject("txn");
            String txid = txn != null ? txn.optString("txid", "") : tx.optString("txid", "");
            long timestamp = txn != null ? txn.optLong("timestamp", 0) : tx.optLong("timestamp", 0);
            long fee = txn != null ? txn.optLong("fee", 0) : tx.optLong("fee", 0);

            addDetailRow("Status:", confirmed ? "Confirmed" : "Unconfirmed");
            addDetailRow("Block Height:", String.valueOf(height));
            addTxidRow("Transaction ID:", txid);
            addDetailRow("Timestamp:", formatTimestamp(timestamp));
            addDetailRow("Fee:", String.format("%.6f AIX", fee / 1000000.0));

            addDivider();

            if (txn != null) {
                JSONArray inputs = txn.optJSONArray("inputs");
                addSectionTitle("Inputs (" + inputs.length() + ")");

                for (int i = 0; i < inputs.length(); i++) {
                    Object input = inputs.get(i);
                    if (input instanceof JSONObject) {
                        JSONObject inp = (JSONObject) input;
                        String uxid = inp.optString("uxid", "");
                        String owner = inp.optString("owner", "");
                        String coins = inp.optString("coins", "0");
                        addInputOutputRow(owner, coins, true);
                    } else {
                        addTextRow(input.toString());
                    }
                }

                addDivider();

                JSONArray outputs = txn.optJSONArray("outputs");
                addSectionTitle("Outputs (" + outputs.length() + ")");

                for (int i = 0; i < outputs.length(); i++) {
                    JSONObject output = outputs.getJSONObject(i);
                    String dst = output.optString("dst", "");
                    String coins = output.optString("coins", "0");
                    addInputOutputRow(dst, coins, false);
                }
            }

        } catch (Exception e) {
            addErrorText("Error: " + e.getMessage());
        }
    }

    private void addDetailRow(String label, String value) {
        LinearLayout row = new LinearLayout(requireContext());
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(0, 8, 0, 8);

        TextView labelView = new TextView(requireContext());
        labelView.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        labelView.setText(label);
        labelView.setTextSize(14);
        labelView.setTextColor(getResources().getColor(R.color.secondary_text, null));

        TextView valueView = new TextView(requireContext());
        valueView.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        valueView.setText(value);
        valueView.setTextSize(14);

        row.addView(labelView);
        row.addView(valueView);
        layoutDetails.addView(row);
    }

    private void addTxidRow(String label, String txid) {
        TextView labelView = new TextView(requireContext());
        labelView.setText(label);
        labelView.setTextSize(14);
        labelView.setTextColor(getResources().getColor(R.color.secondary_text, null));
        labelView.setPadding(0, 16, 0, 4);
        layoutDetails.addView(labelView);

        TextView txidView = new TextView(requireContext());
        txidView.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        txidView.setText(formatWithBreaks(txid));
        txidView.setTextSize(11);
        txidView.setTypeface(Typeface.MONOSPACE);
        txidView.setBackgroundColor(getResources().getColor(R.color.light_surface, null));
        txidView.setPadding(12, 8, 12, 8);
        txidView.setSingleLine(false);

        txidView.setOnClickListener(v -> {
            ClipboardManager clipboard = (ClipboardManager) requireContext().getSystemService(Context.CLIPBOARD_SERVICE);
            ClipData clip = ClipData.newPlainText("Transaction ID", txid);
            clipboard.setPrimaryClip(clip);
            Toast.makeText(getActivity(), "Copied to clipboard", Toast.LENGTH_SHORT).show();
        });

        layoutDetails.addView(txidView);
    }

    private String formatWithBreaks(String text) {
        if (text.length() <= 24) return text;
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < text.length(); i += 24) {
            if (i > 0) sb.append("\n");
            sb.append(text.substring(i, Math.min(i + 24, text.length())));
        }
        return sb.toString();
    }

    private void addInputOutputRow(String address, String coins, boolean isInput) {
        LinearLayout card = new LinearLayout(requireContext());
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(12, 8, 12, 8);
        card.setBackgroundColor(getResources().getColor(R.color.light_surface, null));

        TextView addressView = new TextView(requireContext());
        addressView.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        addressView.setText(address);
        addressView.setTextSize(12);
        addressView.setTypeface(Typeface.MONOSPACE);

        TextView amountView = new TextView(requireContext());
        double amount = Double.parseDouble(coins.replace(",", ""));
        amountView.setText(String.format("%.6f AIX", amount));
        amountView.setTextSize(14);
        amountView.setTextColor(isInput ? getResources().getColor(R.color.error, null) : getResources().getColor(R.color.success, null));
        amountView.setPadding(0, 4, 0, 0);

        card.addView(addressView);
        card.addView(amountView);

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.setMargins(0, 4, 0, 4);
        card.setLayoutParams(params);

        layoutDetails.addView(card);
    }

    private void addSectionTitle(String title) {
        TextView titleView = new TextView(requireContext());
        titleView.setText(title);
        titleView.setTextSize(16);
        titleView.setTypeface(null, Typeface.BOLD);
        titleView.setPadding(0, 16, 0, 8);
        layoutDetails.addView(titleView);
    }

    private void addDivider() {
        View divider = new View(requireContext());
        divider.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 1));
        divider.setBackgroundColor(getResources().getColor(R.color.light_divider, null));
        divider.setPadding(0, 16, 0, 16);
        layoutDetails.addView(divider);
    }

    private void addTextRow(String text) {
        TextView textView = new TextView(requireContext());
        textView.setText(text);
        textView.setTextSize(12);
        textView.setPadding(0, 4, 0, 4);
        layoutDetails.addView(textView);
    }

    private void addErrorText(String error) {
        addTextRow("Error: " + error);
    }

    private String formatTimestamp(long timestamp) {
        if (timestamp == 0) return "-";
        return dateFormat.format(new Date(timestamp * 1000));
    }
}
