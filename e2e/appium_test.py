import os
import pytest
from appium import webdriver
from appium.options.android import UiAutomator2Options
from appium.webdriver.common.appiumby import AppiumBy
from selenium.webdriver.support.ui import WebDriverWait
from selenium.webdriver.support import expected_conditions as EC


@pytest.fixture(scope="module")
def driver():
    apk_path = os.environ.get(
        "APK_PATH",
        os.path.abspath("app/build/outputs/apk/debug/app-debug.apk"),
    )
    options = UiAutomator2Options()
    options.platform_name = "Android"
    options.automation_name = "UiAutomator2"
    options.device_name = os.environ.get("ANDROID_DEVICE_NAME", "emulator-5554")
    options.app = apk_path
    options.app_package = "com.example.pddapp"
    options.app_activity = "com.example.pddapp.MainActivity"
    options.auto_grant_permissions = True
    options.new_command_timeout = 120

    appium_url = os.environ.get("APPIUM_SERVER_URL", "http://127.0.0.1:4723")
    drv = webdriver.Remote(appium_url, options=options)
    yield drv
    drv.quit()


def test_splash_to_auth_and_validation_flow(driver):
    wait = WebDriverWait(driver, 25)

    # 1. Splash screen -> tap Get Started
    get_started = wait.until(
        EC.presence_of_element_located(
            (AppiumBy.ANDROID_UIAUTOMATOR, 'new UiSelector().text("Get Started")')
        )
    )
    assert get_started.is_displayed()
    get_started.click()

    # 2. Auth screen -> verify Welcome Back and Log In button
    welcome_title = wait.until(
        EC.presence_of_element_located(
            (AppiumBy.ANDROID_UIAUTOMATOR, 'new UiSelector().text("Welcome Back")')
        )
    )
    assert welcome_title.is_displayed()

    # 3. Switch to Sign Up tab and verify Full Name field appears
    sign_up_tab = wait.until(
        EC.presence_of_element_located(
            (AppiumBy.ANDROID_UIAUTOMATOR, 'new UiSelector().text("Sign Up")')
        )
    )
    sign_up_tab.click()

    full_name_label = wait.until(
        EC.presence_of_element_located(
            (AppiumBy.ANDROID_UIAUTOMATOR, 'new UiSelector().text("Full Name")')
        )
    )
    assert full_name_label.is_displayed()

    # 4. Switch back to Log In tab and trigger empty-form validation
    login_tab = wait.until(
        EC.presence_of_element_located(
            (AppiumBy.ANDROID_UIAUTOMATOR, 'new UiSelector().text("Log In")')
        )
    )
    login_tab.click()

    submit_btn = wait.until(
        EC.presence_of_element_located(
            (
                AppiumBy.ANDROID_UIAUTOMATOR,
                'new UiScrollable(new UiSelector().scrollable(true))'
                '.scrollIntoView(new UiSelector().resourceId("auth_submit_button"))',
            )
        )
    )
    submit_btn.click()

    error_text = wait.until(
        EC.presence_of_element_located(
            (
                AppiumBy.ANDROID_UIAUTOMATOR,
                'new UiScrollable(new UiSelector().scrollable(true))'
                '.scrollIntoView(new UiSelector().text("Please enter email and password"))',
            )
        )
    )
    assert error_text.is_displayed()
