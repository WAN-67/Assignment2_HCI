package com.example.assignment2hci.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;

import com.example.assignment2hci.R;

/**
 * Reusable frontend demo fragment for bottom navigation tabs (Home, Playground, Shop, Profile).
 */
public class DemoTabFragment extends Fragment {

    public static final String TAB_HOME = "home";
    public static final String TAB_PLAYGROUND = "playground";
    public static final String TAB_SHOP = "shop";
    public static final String TAB_PROFILE = "profile";
    private static final String ARG_TAB = "arg_tab";

    @NonNull
    public static DemoTabFragment newInstance(@NonNull String tab) {
        DemoTabFragment fragment = new DemoTabFragment();
        Bundle args = new Bundle();
        args.putString(ARG_TAB, tab);
        fragment.setArguments(args);
        return fragment;
    }

    @NonNull
    private String getTab() {
        Bundle args = getArguments();
        String tab = args != null ? args.getString(ARG_TAB) : null;
        return tab != null ? tab : TAB_HOME;
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        int layoutId;
        switch (getTab()) {
            case TAB_PLAYGROUND:
                layoutId = R.layout.fragment_demo_playground;
                break;
            case TAB_SHOP:
                layoutId = R.layout.fragment_demo_shop;
                break;
            case TAB_PROFILE:
                layoutId = R.layout.fragment_demo_profile;
                break;
            case TAB_HOME:
            default:
                layoutId = R.layout.fragment_demo_home;
                break;
        }
        return inflater.inflate(layoutId, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        String activeTab = getTab();
        highlightActiveTab(view, activeTab);

        View navHome = view.findViewById(R.id.nav_home);
        View navPlayground = view.findViewById(R.id.nav_playground);
        View navSos = view.findViewById(R.id.nav_sos);
        View navShop = view.findViewById(R.id.nav_shop);
        View navProfile = view.findViewById(R.id.nav_profile);

        if (navHome != null) {
            navHome.setOnClickListener(v -> switchTab(TAB_HOME));
        }
        if (navPlayground != null) {
            navPlayground.setOnClickListener(v -> switchTab(TAB_PLAYGROUND));
        }
        if (navShop != null) {
            navShop.setOnClickListener(v -> switchTab(TAB_SHOP));
        }
        if (navProfile != null) {
            navProfile.setOnClickListener(v -> switchTab(TAB_PROFILE));
        }
        if (navSos != null) {
            navSos.setOnClickListener(v -> returnToScanner());
        }

        View openScannerBtn = view.findViewById(R.id.btn_home_open_scanner);
        if (openScannerBtn != null) {
            openScannerBtn.setOnClickListener(v -> returnToScanner());
        }
        View playgroundAction = view.findViewById(R.id.btn_playground_action1);
        if (playgroundAction != null) {
            playgroundAction.setOnClickListener(v ->
                    Toast.makeText(requireContext(), "Sent virtual treat to Lucky!", Toast.LENGTH_SHORT).show());
        }
        View shopItem1 = view.findViewById(R.id.btn_shop_item1);
        if (shopItem1 != null) {
            shopItem1.setOnClickListener(v ->
                    Toast.makeText(requireContext(), "Added First-Aid Kit to cart (Demo)", Toast.LENGTH_SHORT).show());
        }
        View shopItem2 = view.findViewById(R.id.btn_shop_item2);
        if (shopItem2 != null) {
            shopItem2.setOnClickListener(v ->
                    Toast.makeText(requireContext(), "Added Stray Meal Pack to cart (Demo)", Toast.LENGTH_SHORT).show());
        }
    }

    private void switchTab(@NonNull String targetTab) {
        if (targetTab.equals(getTab())) {
            return;
        }
        getParentFragmentManager().beginTransaction()
                .replace(R.id.fragment_container, DemoTabFragment.newInstance(targetTab))
                .commit();
    }

    private void returnToScanner() {
        FragmentManager fm = getParentFragmentManager();
        fm.popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE);
        fm.beginTransaction()
                .replace(R.id.fragment_container, new RescueScannerFragment())
                .commit();
    }

    private void highlightActiveTab(@NonNull View root, @NonNull String activeTab) {
        int activeColor = ContextCompat.getColor(requireContext(), R.color.paws_orange);
        if (TAB_HOME.equals(activeTab)) {
            tintNav(root, R.id.iv_nav_home, R.id.tv_nav_home, activeColor);
        } else if (TAB_PLAYGROUND.equals(activeTab)) {
            tintNav(root, R.id.iv_nav_playground, R.id.tv_nav_playground, activeColor);
        } else if (TAB_SHOP.equals(activeTab)) {
            tintNav(root, R.id.iv_nav_shop, R.id.tv_nav_shop, activeColor);
        } else if (TAB_PROFILE.equals(activeTab)) {
            tintNav(root, R.id.iv_nav_profile, R.id.tv_nav_profile, activeColor);
        }
    }

    private void tintNav(@NonNull View root, int iconId, int labelId, int color) {
        ImageView iv = root.findViewById(iconId);
        TextView tv = root.findViewById(labelId);
        if (iv != null) {
            iv.setColorFilter(color);
        }
        if (tv != null) {
            tv.setTextColor(color);
        }
    }
}
