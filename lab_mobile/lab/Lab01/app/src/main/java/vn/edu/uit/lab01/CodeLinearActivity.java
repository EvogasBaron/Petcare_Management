package vn.edu.uit.lab01;

import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.LinearLayout.LayoutParams;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

/**
 * THỰC HÀNH 1a – Khởi tạo LinearLayout bằng CODE (không dùng file XML).
 *
 * Cây giao diện tạo ra:
 *   llParentContainer (VERTICAL)
 *     ├── llNameContainer (HORIZONTAL):    "Name: "    "John Doe"
 *     └── llAddressContainer (HORIZONTAL): "Address:"  "911 Hollywood Blvd"
 */
public class CodeLinearActivity extends AppCompatActivity {

    // Khai báo biến
    private LinearLayout llNameContainer, llAddressContainer, llParentContainer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setTitle("1a. LinearLayout bằng code");

        // Gọi các hàm vừa tạo. Thứ tự quan trọng: phải tạo 2 container con
        // trước, vì createParentContainer() sẽ addView() 2 container đó.
        createNameContainer();
        createAddressContainer();
        createParentContainer();

        // Thay vì setContentView(R.layout.xxx) ta truyền thẳng View gốc vào.
        setContentView(llParentContainer);
    }

    private void createNameContainer() {
        llNameContainer = new LinearLayout(this);
        llNameContainer.setLayoutParams(new LayoutParams(LayoutParams.MATCH_PARENT,
                LayoutParams.WRAP_CONTENT));
        llNameContainer.setOrientation(LinearLayout.HORIZONTAL);

        TextView tvName = new TextView(this);
        tvName.setText("Name: ");
        llNameContainer.addView(tvName);

        TextView tvNameValue = new TextView(this);
        tvNameValue.setText("John Doe");
        llNameContainer.addView(tvNameValue);
    }

    private void createAddressContainer() {
        llAddressContainer = new LinearLayout(this);
        llAddressContainer.setLayoutParams(new LayoutParams(LayoutParams.MATCH_PARENT,
                LayoutParams.WRAP_CONTENT));
        llAddressContainer.setOrientation(LinearLayout.HORIZONTAL);

        TextView tvAddress = new TextView(this);
        tvAddress.setText("Address:");
        llAddressContainer.addView(tvAddress);

        TextView tvAddressValue = new TextView(this);
        tvAddressValue.setText("911 Hollywood Blvd");
        llAddressContainer.addView(tvAddressValue);
    }

    private void createParentContainer() {
        llParentContainer = new LinearLayout(this);
        llParentContainer.setLayoutParams(new LayoutParams(LayoutParams.MATCH_PARENT,
                LayoutParams.MATCH_PARENT));
        llParentContainer.setOrientation(LinearLayout.VERTICAL);

        llParentContainer.addView(llNameContainer);
        llParentContainer.addView(llAddressContainer);
    }
}
