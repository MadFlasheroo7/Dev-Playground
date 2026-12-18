# DevControls FunctionGemma 270M Pipeline

Generates synthetic training traces for `DevControlsToolSet`, LoRA-finetunes `google/functiongemma-270m-it`, exports a Q8 `ekv2048` `.tflite` via `litert-torch`, and packages `devcontrols_actions_q8_ekv2048.litertlm` via `litert-lm-builder`.

## 1. Install Dependencies
```bash
pip install -U transformers trl peft datasets torch litert-torch litert-lm litert-lm-builder pytest
huggingface-cli login   # Accept google/functiongemma-270m-it license on Hugging Face first
```

## 2. Generate & Validate Dataset
```bash
python3 tools/functiongemma/generate_dataset.py --count 1600
pytest tools/functiongemma/test_dataset.py
```

## 3. Fine-Tune, Export & Package
```bash
python3 tools/functiongemma/finetune_export.py --epochs 3
```

## 4. Smoke-Test Locally & Push to Device
```bash
litert-lm describe tools/functiongemma/build/devcontrols_actions_q8_ekv2048.litertlm
litert-lm run tools/functiongemma/build/devcontrols_actions_q8_ekv2048.litertlm --prompt="Check for new updates"

# Or import directly via DevControls -> Edge AI Actions -> Models -> Import local .litertlm file
```
