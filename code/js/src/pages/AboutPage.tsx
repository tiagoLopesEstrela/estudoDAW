import React from 'react';
import {NavBarBase} from "../components/layout/NavBar.tsx";
export const AboutPage: React.FC = () => {
    return (
        <div style={{ padding: '100px' }}>
            <h1>Poker Dice Game</h1>
            <NavBarBase
                children={undefined}>
            </NavBarBase>
            <p>Trabalho realizado no âmbito da unidade curricular Desenvolvimento de Aplicações Web 2025/26</p>
            <p> Instituição: Instituto Superior de Engenharia de Lisboa </p>
            <p>Autores: Luka Roca , Tiago Estrela e Daniel Pereira</p>
        </div>
    );
};