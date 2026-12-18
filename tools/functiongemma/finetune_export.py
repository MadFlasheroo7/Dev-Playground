#!/usr/bin/env python3
"""
Fine-tune google/functiongemma-270m-it with LoRA on DevControls JSONL traces,
merge weights, export to quantized .tflite via litert-torch (ekv2048),
and package into a .litertlm container via litert-lm-builder.
"""

from __future__ import annotations

import argparse
import subprocess
from pathlib import Path


def train_and_merge(model_id: str, train_jsonl: Path, merged_dir: Path, epochs: int) -> None:
    import torch
    from datasets import load_dataset
    from peft import LoraConfig
    from transformers import AutoModelForCausalLM, AutoTokenizer
    from trl import SFTConfig, SFTTrainer

    dataset = load_dataset("json", data_files={"train": str(train_jsonl)})["train"]
    tokenizer = AutoTokenizer.from_pretrained(model_id)
    model = AutoModelForCausalLM.from_pretrained(model_id, torch_dtype=torch.bfloat16)

    lora = LoraConfig(
        r=16,
        lora_alpha=32,
        lora_dropout=0.05,
        target_modules=["q_proj", "k_proj", "v_proj", "o_proj", "gate_proj", "up_proj", "down_proj"],
        task_type="CAUSAL_LM",
    )
    trainer = SFTTrainer(
        model=model,
        train_dataset=dataset,
        peft_config=lora,
        args=SFTConfig(
            output_dir=str(merged_dir / "checkpoints"),
            per_device_train_batch_size=4,
            gradient_accumulation_steps=4,
            learning_rate=2e-4,
            num_train_epochs=epochs,
            max_seq_length=2048,
            logging_steps=20,
            save_strategy="no",
            bf16=True,
        ),
    )
    trainer.train()
    merged = trainer.model.merge_and_unload()
    merged_dir.mkdir(parents=True, exist_ok=True)
    merged.save_pretrained(merged_dir)
    tokenizer.save_pretrained(merged_dir)


def export_and_package(merged_dir: Path, tflite_dir: Path, out_litertlm: Path) -> None:
    tflite_dir.mkdir(parents=True, exist_ok=True)
    subprocess.run(
        [
            "litert-torch",
            "export_hf",
            f"--model={merged_dir}",
            f"--output_dir={tflite_dir}",
            "--kv_cache_max_len=2048",
            "--quantize=dynamic_int8",
            "--externalize_embedder",
        ],
        check=True,
    )
    tflite_files = list(tflite_dir.glob("*.tflite"))
    if not tflite_files:
        raise FileNotFoundError(f"No .tflite exported in {tflite_dir}")

    sp_model = merged_dir / "tokenizer.model"
    subprocess.run(
        [
            "litert-lm-builder",
            "tflite_model",
            "--path",
            str(tflite_files[0]),
            "sp_tokenizer",
            "--path",
            str(sp_model),
            "output",
            "--path",
            str(out_litertlm),
        ],
        check=True,
    )


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--model-id", default="google/functiongemma-270m-it")
    parser.add_argument("--train-jsonl", type=Path, default=Path("tools/functiongemma/data/train.jsonl"))
    parser.add_argument("--work-dir", type=Path, default=Path("tools/functiongemma/build"))
    parser.add_argument("--epochs", type=int, default=3)
    args = parser.parse_args()

    merged_dir = args.work_dir / "merged_hf"
    tflite_dir = args.work_dir / "tflite"
    out_litertlm = args.work_dir / "devcontrols_actions_q8_ekv2048.litertlm"

    train_and_merge(args.model_id, args.train_jsonl, merged_dir, args.epochs)
    export_and_package(merged_dir, tflite_dir, out_litertlm)
    print(f"Packaged custom model: {out_litertlm}")


if __name__ == "__main__":
    main()
