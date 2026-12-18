from generate_dataset import TOOL_DECLARATIONS, build_samples, format_function_call


def test_build_samples_schema() -> None:
    samples = build_samples(seed=7, target_count=100)
    assert len(samples) == 100
    valid_names = {t["name"] for t in TOOL_DECLARATIONS}
    for row in samples:
        text = row["text"]
        assert "<start_of_turn>developer" in text
        assert "<start_of_turn>user" in text
        assert "<start_of_turn>model" in text
        tool = row["tool_name"]
        if tool is not None:
            assert tool in valid_names
            assert f"<start_function_call>call:{tool}" in text


def test_format_function_call_escapes() -> None:
    call = format_function_call("set_dev_setting", {"setting": "wireless_adb", "enabled": True})
    assert call == "<start_function_call>call:set_dev_setting{setting:<escape>wireless_adb<escape>,enabled:true}<end_function_call>"
