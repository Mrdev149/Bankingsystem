import { useId, useState } from "react";
import Icon from "./Icons";

export default function FloatField({ label, icon = "user", helperText, prefix, className = "", ...inputProps }) {
  const generatedId = useId();
  const inputId = inputProps.id ?? generatedId;
  const inputType = inputProps.type ?? "text";
  const [passwordVisible, setPasswordVisible] = useState(false);

  return (
    <div className={`float-field-wrap${className ? ` ${className}` : ""}`}>
      <div className="float-field">
        <Icon name={icon} className="float-field-icon" />
        {prefix && <span className="float-field-prefix" aria-hidden="true">{prefix}</span>}
        <input {...inputProps} id={inputId} type={inputType === "password" && passwordVisible ? "text" : inputType} placeholder={inputProps.placeholder ?? " "} />
        <label htmlFor={inputId}>{label}</label>
        {inputType === "password" && <button className="password-toggle" type="button" aria-label={passwordVisible ? "Hide password" : "Show password"}
          aria-pressed={passwordVisible} onClick={() => setPasswordVisible((visible) => !visible)}><Icon name={passwordVisible ? "eyeOff" : "eye"} /></button>}
      </div>
      {helperText && <small className="field-helper">{helperText}</small>}
    </div>
  );
}