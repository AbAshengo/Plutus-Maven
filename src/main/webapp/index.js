
document.getElementsByTagName("body")[0].style.width = `${window.innerWidth - (window.innerWidth * 0.0215)}px`;
document.getElementsByTagName("body")[0].style.height = `${window.innerHeight - (window.innerHeight * 0.02)}px`;
document.getElementById("core").style.width = `${document.getElementsByTagName("body")[0].clientWidth}px`;
document.getElementById("core").style.height = `${document.getElementsByTagName("body")[0].clientHeight}px`;
document.getElementById("descriptor").style.transform = `translateY(${document.getElementsByTagName("body")[0].clientHeight * 0.15}px)`;

document.getElementById("terminator").addEventListener('mouseenter', (event)=>{
    document.getElementsByTagName("body")[0].style.border = `solid 2.5px rgba(252, 3, 127, 0.8)`;
    document.getElementById("core").style.backgroundColor = `rgba(235, 35, 118, 0.35)`;

    event.target.onclick = (event)=>{
        window.close();
    };

    event.target.onmouseleave = (event)=>{
        document.getElementsByTagName("body")[0].style.border = `none`;
        document.getElementById("core").style.backgroundColor = `transparent`;
    };
});