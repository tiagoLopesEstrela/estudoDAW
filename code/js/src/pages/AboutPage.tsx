import React from 'react';
import {NavBarBase} from "../components/layout/NavBar.tsx";
import {useNavigate} from "react-router-dom";
export const AboutPage: React.FC = () => {
    const navigate = useNavigate();
    const handleCancel = () => {
        navigate(-1);
    };
    return (
        <div style={{ padding: '100px' }}>
            <h1>Poker Dice Game</h1>
            <NavBarBase
                children={undefined}>
            </NavBarBase>
            <p>Trabalho realizado no âmbito da unidade curricular Desenvolvimento de Aplicações Web 2025/26</p>
            <p> Instituição: Instituto Superior de Engenharia de Lisboa </p>
            <p>Autores: Luka Roca , Tiago Estrela e Daniel Pereira</p>


            <button
                onClick={handleCancel}
                style={{
                    padding: '10px 20px',
                    backgroundColor: '#6c757d',
                    color: 'white',
                    border: 'none',
                    borderRadius: '5px',
                    cursor: 'pointer'
                }}
            >
                Voltar atrás
            </button>
        </div>
    );
};